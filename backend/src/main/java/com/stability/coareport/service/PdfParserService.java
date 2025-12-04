package com.stability.coareport.service;

import com.stability.coareport.dto.ParsedPdfData;
import com.stability.coareport.dto.TestResultDto;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.pdfbox.text.TextPosition;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class PdfParserService {

    private static final org.slf4j.Logger logger = org.slf4j.LoggerFactory.getLogger(PdfParserService.class);

    private static final boolean KEEP_PARENT_HEADERS = true;

    static class Cell {
        final float x;
        final String text;
        Cell(float x, String text) { this.x = x; this.text = text; }
    }

    static class Row {
        final float y;
        final List<Cell> cells = new ArrayList<>();
        Row(float y) { this.y = y; }
    }

    static class PageText {
        final List<Row> rows = new ArrayList<>();
    }

    private static class PositionStripper extends PDFTextStripper {
        private final List<PageText> pages = new ArrayList<>();
        private PageText currentPage;

        PositionStripper() throws IOException {
            super();
            setSortByPosition(true);
        }

        List<PageText> getPages() { return pages; }

        @Override
        protected void startPage(org.apache.pdfbox.pdmodel.PDPage page) throws IOException {
            currentPage = new PageText();
            pages.add(currentPage);
            super.startPage(page);
        }

        @Override
        protected void writeString(String string, List<TextPosition> textPositions) throws IOException {
            if (currentPage == null || textPositions.isEmpty()) return;

            Map<Integer, List<TextPosition>> lineBuckets = new LinkedHashMap<>();
            for (TextPosition tp : textPositions) {
                int key = Math.round(tp.getYDirAdj());
                lineBuckets.computeIfAbsent(key, k -> new ArrayList<>()).add(tp);
            }

            for (List<TextPosition> line : lineBuckets.values()) {
                line.sort(Comparator.comparing(TextPosition::getXDirAdj));
                float y = line.get(0).getYDirAdj();
                Row row = new Row(y);

                StringBuilder word = new StringBuilder();
                float wordStartX = -1f;
                float lastRight = -1f;

                for (TextPosition tp : line) {
                    float x = tp.getXDirAdj();
                    float right = x + tp.getWidth();
                    String ch = tp.getUnicode();

                    if (lastRight >= 0) {
                        float gap = x - lastRight;
                        if (gap > tp.getWidthOfSpace() / 2.0) {
                            if (word.length() > 0) {
                                row.cells.add(new Cell(wordStartX >= 0 ? wordStartX : x, word.toString().trim()));
                                word.setLength(0);
                            }
                            wordStartX = x;
                        }
                    } else {
                        wordStartX = x;
                    }

                    word.append(ch);
                    lastRight = right;
                }

                if (word.length() > 0) {
                    row.cells.add(new Cell(wordStartX >= 0 ? wordStartX : 0f, word.toString().trim()));
                }

                if (!row.cells.isEmpty()) currentPage.rows.add(row);
            }
        }
    }

    public ParsedPdfData parsePdf(MultipartFile file) throws IOException {
        try (PDDocument document = Loader.loadPDF(file.getBytes())) {
            PositionStripper stripper = new PositionStripper();
            stripper.getText(document);

            ParsedPdfData parsedData = new ParsedPdfData();
            LinkedHashMap<String, String> firstTable = new LinkedHashMap<>();
            LinkedHashMap<String, TestResultDto> secondTable = new LinkedHashMap<>();

            for (PageText page : stripper.getPages()) {
                parsePage(page, firstTable, secondTable);
            }

            mapFirstTableToParsedData(firstTable, parsedData);
            parsedData.setTestResults(new ArrayList<>(secondTable.values()));

            return parsedData;
        }
    }

    private void parsePage(PageText page, LinkedHashMap<String, String> firstTableOut,
                           LinkedHashMap<String, TestResultDto> secondTableOut) {
        int headerIdx = findSecondTableHeader(page.rows);

        if (firstTableOut.isEmpty()) {
            int endIdx = (headerIdx >= 0) ? headerIdx : page.rows.size();
            List<String> rawLines = page.rows.subList(0, endIdx).stream()
                    .map(r -> r.cells.stream().map(c -> c.text).collect(Collectors.joining(" ")).trim())
                    .filter(s -> !s.isEmpty())
                    .collect(Collectors.toList());
            List<String> mergedLines = mergeMultilineFields(rawLines);
            logger.info("=== MERGED LINES FOR HEADER PARSING (Total: {}) ===", mergedLines.size());
            for (int i = 0; i < Math.min(mergedLines.size(), 40); i++) {
                logger.info("Line {}: {}", i, mergedLines.get(i));
            }
            logger.info("=== END MERGED LINES ===");
            parseFirstTableDeterministic(mergedLines, firstTableOut);
        }

        parseSecondTableRows(page.rows, secondTableOut);
    }

    private List<String> mergeMultilineFields(List<String> lines) {
        List<String> merged = new ArrayList<>();

        for (int i = 0; i < lines.size(); i++) {
            String currentLine = lines.get(i);

            if (currentLine.equals("Condition period Date") && !merged.isEmpty()) {
                String prevLine = merged.get(merged.size() - 1);
                if (prevLine.startsWith("Storage ")) {
                    // Expected format: "Storage 25C/60%RH Schedule 646 DayS Schedule 15-DEC-2024"
                    // Need to produce: "Storage Condition 25C/60%RH Schedule period 646 DayS Schedule Date 15-DEC-2024"

                    String afterStorage = prevLine.substring("Storage ".length()).trim();

                    // Find first "Schedule"
                    int firstScheduleIdx = afterStorage.indexOf("Schedule ");
                    if (firstScheduleIdx > 0) {
                        String storageValue = afterStorage.substring(0, firstScheduleIdx).trim();
                        String afterFirstSchedule = afterStorage.substring(firstScheduleIdx + "Schedule ".length()).trim();

                        // Find second "Schedule"
                        int secondScheduleIdx = afterFirstSchedule.indexOf("Schedule ");
                        if (secondScheduleIdx > 0) {
                            String periodValue = afterFirstSchedule.substring(0, secondScheduleIdx).trim();
                            String dateValue = afterFirstSchedule.substring(secondScheduleIdx + "Schedule ".length()).trim();

                            String combined = String.format("Storage Condition %s Schedule period %s Schedule Date %s",
                                    storageValue, periodValue, dateValue);
                            logger.info("Merged 'Condition period Date' with previous line: {} -> {}", prevLine, combined);
                            merged.set(merged.size() - 1, combined);
                            continue;
                        }
                    }
                }
            }

            if (currentLine.startsWith("Condition ") && currentLine.contains("period") && currentLine.contains("Date") && !merged.isEmpty()) {
                String prevLine = merged.get(merged.size() - 1);
                if (prevLine.startsWith("Storage ")) {
                    String storageValue = prevLine.substring("Storage ".length()).trim();
                    String beforePeriod = storageValue.substring(0, storageValue.indexOf("Schedule")).trim();
                    String afterSchedule = storageValue.substring(storageValue.indexOf("Schedule")).trim();
                    String combined = "Storage Condition " + beforePeriod + " " +
                            afterSchedule.replace("Schedule ", "Schedule period ")
                                    .replace("Schedule period Schedule ", "Schedule period ");
                    merged.set(merged.size() - 1, combined + " Schedule Date");
                    continue;
                }
            }

            if (currentLine.equals("orientation Type") && !merged.isEmpty()) {
                String prevLine = merged.get(merged.size() - 1);
                if (prevLine.startsWith("Sample ")) {
                    String combined = prevLine.replace("Sample ", "Sample orientation ")
                            .replace("Packing ", "Packing Type ")
                            .replace("Packing Type Type ", "Packing Type ");
                    logger.info("Merged 'orientation Type' with previous line: {} -> {}", prevLine, combined);
                    merged.set(merged.size() - 1, combined);
                    continue;
                }
            }

            if (currentLine.startsWith("orientation ") && currentLine.contains("Type") && !merged.isEmpty()) {
                String prevLine = merged.get(merged.size() - 1);
                if (prevLine.startsWith("Sample ")) {
                    String combined = prevLine.replace("Sample ", "Sample orientation ")
                            .replace("Packing ", "Packing Type ");
                    merged.set(merged.size() - 1, combined);
                    continue;
                }
            }

            if (currentLine.equals("Name") && !merged.isEmpty()) {
                String prevLine = merged.get(merged.size() - 1);
                if (prevLine.startsWith("Product ")) {
                    String combined = "Product Name " + prevLine.substring("Product ".length()).trim();
                    merged.set(merged.size() - 1, combined);
                    continue;
                }
            }

            if (currentLine.equals("Code") && !merged.isEmpty()) {
                String prevLine = merged.get(merged.size() - 1);
                if (prevLine.startsWith("Product ")) {
                    String combined = "Product Code " + prevLine.substring("Product ".length()).trim();
                    merged.set(merged.size() - 1, combined);
                    continue;
                }
            }

            if (currentLine.startsWith("ID ") && !merged.isEmpty()) {
                String prevLine = merged.get(merged.size() - 1);
                if (prevLine.startsWith("Specification ")) {
                    String combined = "Specification ID " + prevLine.substring("Specification ".length()).trim() + " " + currentLine.substring("ID ".length()).trim();
                    merged.set(merged.size() - 1, combined);
                    continue;
                } else if (prevLine.contains("Protocol ") && !prevLine.contains("Protocol ID")) {
                    String combined = prevLine.replace("Protocol ", "Protocol ID ");
                    if (currentLine.length() > "ID ".length()) {
                        String restOfId = currentLine.substring("ID ".length()).trim();
                        combined = combined + restOfId;
                    }
                    merged.set(merged.size() - 1, combined);
                    continue;
                }
            }

            if (currentLine.equals("Condition") && !merged.isEmpty()) {
                String prevLine = merged.get(merged.size() - 1);
                if (prevLine.equals("Storage")) {
                    merged.set(merged.size() - 1, "Storage Condition");
                    continue;
                }
            }

            if (currentLine.startsWith("Condition ") && !merged.isEmpty()) {
                String prevLine = merged.get(merged.size() - 1);
                if (prevLine.equals("Storage")) {
                    merged.set(merged.size() - 1, "Storage Condition " + currentLine.substring("Condition ".length()).trim());
                    continue;
                }
            }

            if (currentLine.equals("orientation") && !merged.isEmpty()) {
                String prevLine = merged.get(merged.size() - 1);
                if (prevLine.equals("Sample")) {
                    merged.set(merged.size() - 1, "Sample orientation");
                    continue;
                }
            }

            if (currentLine.startsWith("orientation ") && !merged.isEmpty()) {
                String prevLine = merged.get(merged.size() - 1);
                if (prevLine.equals("Sample")) {
                    merged.set(merged.size() - 1, "Sample orientation " + currentLine.substring("orientation ".length()).trim());
                    continue;
                }
            }

            if (currentLine.equals("Type") && !merged.isEmpty()) {
                String prevLine = merged.get(merged.size() - 1);
                if (prevLine.endsWith("Packing")) {
                    merged.set(merged.size() - 1, prevLine + " Type");
                    continue;
                }
            }

            if (currentLine.startsWith("Type ") && !merged.isEmpty()) {
                String prevLine = merged.get(merged.size() - 1);
                if (prevLine.endsWith("Packing")) {
                    merged.set(merged.size() - 1, prevLine + " " + currentLine);
                    continue;
                }
            }

            if (currentLine.equals("period") && !merged.isEmpty()) {
                String prevLine = merged.get(merged.size() - 1);
                if (prevLine.contains("Schedule")) {
                    merged.set(merged.size() - 1, prevLine + " period");
                    continue;
                }
            }

            if (currentLine.startsWith("period ") && !merged.isEmpty()) {
                String prevLine = merged.get(merged.size() - 1);
                if (prevLine.contains("Schedule")) {
                    merged.set(merged.size() - 1, prevLine + " " + currentLine);
                    continue;
                }
            }

            if (currentLine.equals("Date") && !merged.isEmpty()) {
                String prevLine = merged.get(merged.size() - 1);
                if (prevLine.contains("Schedule")) {
                    merged.set(merged.size() - 1, prevLine + " Date");
                    continue;
                }
            }

            if (currentLine.startsWith("Date ") && !merged.isEmpty()) {
                String prevLine = merged.get(merged.size() - 1);
                if (prevLine.contains("Schedule")) {
                    merged.set(merged.size() - 1, prevLine + " " + currentLine);
                    continue;
                }
            }

            if (currentLine.equals("Size") && !merged.isEmpty()) {
                String prevLine = merged.get(merged.size() - 1);
                if (prevLine.endsWith("Pack")) {
                    merged.set(merged.size() - 1, prevLine + " Size");
                    continue;
                }
            }

            if (currentLine.startsWith("Size ") && !merged.isEmpty()) {
                String prevLine = merged.get(merged.size() - 1);
                if (prevLine.endsWith("Pack")) {
                    merged.set(merged.size() - 1, prevLine + " " + currentLine);
                    continue;
                }
            }

            if (currentLine.equals("vials") && !merged.isEmpty()) {
                String prevLine = merged.get(merged.size() - 1);
                if (prevLine.matches(".*\\d+$")) {
                    merged.set(merged.size() - 1, prevLine + " vials");
                    continue;
                }
            }

            if (currentLine.startsWith("vials ") && !merged.isEmpty()) {
                String prevLine = merged.get(merged.size() - 1);
                if (prevLine.contains("Batch Size") && prevLine.matches(".*\\d+$")) {
                    merged.set(merged.size() - 1, prevLine + " " + currentLine);
                    continue;
                }
            }

            merged.add(currentLine);
        }

        return merged;
    }

    private int findSecondTableHeader(List<Row> rows) {
        for (int i = 0; i < rows.size(); i++) {
            String line = rows.get(i).cells.stream().map(c -> c.text).collect(Collectors.joining(" "));
            if (line.contains("S.No.") && line.contains("Test")
                    && line.contains("Result") && line.contains("Specification")) {
                return i;
            }
        }
        return -1;
    }

    private void parseFirstTableDeterministic(List<String> lines, LinkedHashMap<String,String> out) {
        for (String line : lines) {
            if (line.startsWith("Product Name")) {
                String afterLabel = line.substring("Product Name".length()).trim();
                out.put("Product Name", afterLabel);
            } else if (line.startsWith("Product ") && line.endsWith(" Name")) {
                out.put("Product Name", line.substring("Product ".length(), line.length() - " Name".length()).trim());
            }
            if (line.startsWith("Product Code") && line.contains("B.No.") && line.contains("AR No.")) {
                String afterProduct = line.substring("Product Code".length()).trim();
                String code = before(afterProduct, "B.No.").trim();
                out.put("Product Code", code);
                String afterBnoLabel = afterProduct.substring(afterProduct.indexOf("B.No.") + "B.No.".length()).trim();
                String bno = before(afterBnoLabel, "AR No.").trim();
                out.put("B.No.", bno);
                String arNo = afterBnoLabel.substring(afterBnoLabel.indexOf("AR No.") + "AR No.".length()).trim();
                out.put("AR No.", arNo);
            } else if (line.startsWith("Product ") && line.contains("B.No.") && line.contains("AR No.")) {
                String afterProduct = line.substring("Product ".length()).trim();
                String code = before(afterProduct, "B.No.").trim();
                out.put("Product Code", code);
                String afterBnoLabel = afterProduct.substring(afterProduct.indexOf("B.No.") + "B.No.".length()).trim();
                String bno = before(afterBnoLabel, "AR No.").trim();
                out.put("B.No.", bno);
                String arNo = afterBnoLabel.substring(afterBnoLabel.indexOf("AR No.") + "AR No.".length()).trim();
                out.put("AR No.", arNo);
            }
            if (line.startsWith("Specification ID") && line.contains("Batch Size") && (line.contains("Protocol ID") || line.contains("Protocol "))) {
                String afterSpec = line.substring("Specification ID".length()).trim();
                String specId = before(afterSpec, "Batch Size").trim();
                out.put("Specification ID", specId);
                String afterBatchLabel = afterSpec.substring(afterSpec.indexOf("Batch Size") + "Batch Size".length()).trim();

                String protocolMarker = line.contains("Protocol ID") ? "Protocol ID" : "Protocol ";
                String batchSize = before(afterBatchLabel, protocolMarker).trim();
                out.put("Batch Size", batchSize);

                int protocolIndex = afterBatchLabel.indexOf(protocolMarker);
                if (protocolIndex >= 0) {
                    String afterProtocolLabel = afterBatchLabel.substring(protocolIndex + protocolMarker.length()).trim();
                    out.put("Protocol ID", afterProtocolLabel);
                }
            } else if (line.startsWith("Specification ") && line.contains("Batch Size") && (line.contains("Protocol ID") || line.contains("Protocol "))) {
                String afterSpec = line.substring("Specification ".length()).trim();
                String specId = before(afterSpec, "Batch Size").trim();
                out.put("Specification ID", specId);
                String afterBatchLabel = afterSpec.substring(afterSpec.indexOf("Batch Size") + "Batch Size".length()).trim();

                String protocolMarker = line.contains("Protocol ID") ? "Protocol ID" : "Protocol ";
                String batchSize = before(afterBatchLabel, protocolMarker).trim();
                out.put("Batch Size", batchSize);

                int protocolIndex = afterBatchLabel.indexOf(protocolMarker);
                if (protocolIndex >= 0) {
                    String afterProtocolLabel = afterBatchLabel.substring(protocolIndex + protocolMarker.length()).trim();
                    out.put("Protocol ID", afterProtocolLabel);
                }
            }
            if (line.startsWith("STP No. ")) {
                out.put("STP No.", line.substring("STP No. ".length()).trim());
            }
            if (line.startsWith("Mfg Date ")) {
                String afterMfg = line.substring("Mfg Date ".length()).trim();
                String mfg = before(afterMfg, "Exp.Date").trim();
                out.put("Mfg Date", mfg);
                String exp = afterMfg.substring(afterMfg.indexOf("Exp.Date") + "Exp.Date".length()).trim();
                out.put("Exp.Date", exp);
            }
            if (line.startsWith("Storage Condition") && line.contains("Schedule")) {
                logger.info("Found Storage Condition line: {}", line);
                String afterStorage = line.substring("Storage Condition".length()).trim();
                String cond = before(afterStorage, "Schedule").trim();
                out.put("Storage Condition", cond);
                logger.info("Extracted Storage Condition: {}", cond);

                String afterFirstScheduleLabel = afterStorage.substring(afterStorage.indexOf("Schedule") + "Schedule".length()).trim();
                if (afterFirstScheduleLabel.startsWith("period ")) {
                    afterFirstScheduleLabel = afterFirstScheduleLabel.substring("period ".length()).trim();
                }

                if (afterFirstScheduleLabel.contains("Schedule")) {
                    String period = before(afterFirstScheduleLabel, "Schedule").trim();
                    out.put("Schedule period", period);
                    logger.info("Extracted Schedule period: {}", period);

                    String afterSecondSchedule = afterFirstScheduleLabel.substring(afterFirstScheduleLabel.indexOf("Schedule") + "Schedule".length()).trim();
                    if (afterSecondSchedule.startsWith("Date ")) {
                        afterSecondSchedule = afterSecondSchedule.substring("Date ".length()).trim();
                    }
                    out.put("Schedule Date", afterSecondSchedule);
                    logger.info("Extracted Schedule Date: {}", afterSecondSchedule);
                } else {
                    out.put("Schedule period", afterFirstScheduleLabel);
                    logger.info("Extracted Schedule period (no second Schedule): {}", afterFirstScheduleLabel);
                }
            } else if (line.startsWith("Storage ") && line.contains("Schedule")) {
                logger.info("Found Storage line: {}", line);
                String afterStorage = line.substring("Storage ".length()).trim();
                String cond = before(afterStorage, "Schedule").trim();
                out.put("Storage Condition", cond);

                String afterFirstScheduleLabel = afterStorage.substring(afterStorage.indexOf("Schedule") + "Schedule".length()).trim();
                if (afterFirstScheduleLabel.contains("Schedule")) {
                    String period = before(afterFirstScheduleLabel, "Schedule").trim();
                    out.put("Schedule period", period);
                    String scheduleDate = afterFirstScheduleLabel.substring(afterFirstScheduleLabel.indexOf("Schedule") + "Schedule".length()).trim();
                    out.put("Schedule Date", scheduleDate);
                } else {
                    out.put("Schedule period", afterFirstScheduleLabel);
                }
            }
            if (line.startsWith("Sample orientation") && line.contains("Packing")) {
                logger.info("Found Sample orientation line: {}", line);
                String afterSample = line.substring("Sample orientation".length()).trim();
                String orientation = before(afterSample, "Packing").trim();
                out.put("Sample orientation", orientation);

                String afterPackingLabel = afterSample.substring(afterSample.indexOf("Packing") + "Packing".length()).trim();
                if (afterPackingLabel.startsWith("Type ")) {
                    afterPackingLabel = afterPackingLabel.substring("Type ".length()).trim();
                }

                if (afterPackingLabel.contains("Pack Size")) {
                    String packType = before(afterPackingLabel, "Pack Size").trim();
                    out.put("Packing Type", packType);
                    logger.info("Extracted Packing Type: {}", packType);

                    String afterPackSizeLabel = afterPackingLabel.substring(afterPackingLabel.indexOf("Pack Size") + "Pack Size".length()).trim();
                    out.put("Pack Size", afterPackSizeLabel);
                    logger.info("Extracted Pack Size: {}", afterPackSizeLabel);
                } else {
                    out.put("Packing Type", afterPackingLabel);
                    logger.info("Extracted Packing Type (no Pack Size): {}", afterPackingLabel);
                }
            } else if (line.startsWith("Sample ") && line.contains("Packing")) {
                logger.info("Found Sample line: {}", line);
                String afterSample = line.substring("Sample ".length()).trim();
                String orientation = before(afterSample, "Packing").trim();
                out.put("Sample orientation", orientation);

                String afterPackingLabel = afterSample.substring(afterSample.indexOf("Packing") + "Packing".length()).trim();
                if (afterPackingLabel.contains("Pack Size")) {
                    String packType = before(afterPackingLabel, "Pack Size").trim();
                    out.put("Packing Type", packType);

                    String packSize = afterPackingLabel.substring(afterPackingLabel.indexOf("Pack Size") + "Pack Size".length()).trim();
                    out.put("Pack Size", packSize);
                } else {
                    out.put("Packing Type", afterPackingLabel);
                }
            }
            if (line.startsWith("Remarks:")) {
                out.put("Remarks", line.substring("Remarks:".length()).trim());
            }
            if (line.contains("Checked by") && line.contains("Approved by")) {
                String afterChecked = line.substring(line.indexOf("Checked by") + "Checked by".length()).trim();
                if (afterChecked.startsWith(":")) afterChecked = afterChecked.substring(1).trim();
                String checkedBy = before(afterChecked, "Approved by").trim();
                out.put("Checked by", checkedBy);
                String afterApproved = afterChecked.substring(afterChecked.indexOf("Approved by") + "Approved by".length()).trim();
                if (afterApproved.startsWith(":")) afterApproved = afterApproved.substring(1).trim();
                out.put("Approved by", afterApproved);
            }
        }

        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);

            String lineLower = line.toLowerCase();

            if (!out.containsKey("Schedule period")) {
                if (line.startsWith("Schedule period ")) {
                    out.put("Schedule period", line.substring("Schedule period ".length()).trim());
                    logger.info("Fallback extracted Schedule period: {}", out.get("Schedule period"));
                } else if (lineLower.contains("schedule") && lineLower.contains("period")) {
                    String schedulePattern = "(?i)schedule\\s+period\\s+(.+?)(?=\\s+schedule\\s+date|$)";
                    java.util.regex.Pattern pattern = java.util.regex.Pattern.compile(schedulePattern);
                    java.util.regex.Matcher matcher = pattern.matcher(line);
                    if (matcher.find()) {
                        out.put("Schedule period", matcher.group(1).trim());
                        logger.info("Regex extracted Schedule period: {}", out.get("Schedule period"));
                    }
                }
            }

            if (!out.containsKey("Schedule Date")) {
                if (line.startsWith("Schedule Date ")) {
                    out.put("Schedule Date", line.substring("Schedule Date ".length()).trim());
                    logger.info("Fallback extracted Schedule Date: {}", out.get("Schedule Date"));
                } else if (lineLower.contains("schedule") && lineLower.contains("date")) {
                    String datePattern = "(?i)schedule\\s+date\\s+(.+)";
                    java.util.regex.Pattern pattern = java.util.regex.Pattern.compile(datePattern);
                    java.util.regex.Matcher matcher = pattern.matcher(line);
                    if (matcher.find()) {
                        out.put("Schedule Date", matcher.group(1).trim());
                        logger.info("Regex extracted Schedule Date: {}", out.get("Schedule Date"));
                    }
                }
            }

            if (!out.containsKey("Packing Type")) {
                if (line.startsWith("Packing Type ")) {
                    String afterPackingType = line.substring("Packing Type ".length()).trim();
                    if (afterPackingType.contains("Pack Size")) {
                        String packType = before(afterPackingType, "Pack Size").trim();
                        out.put("Packing Type", packType);
                        String packSize = afterPackingType.substring(afterPackingType.indexOf("Pack Size") + "Pack Size".length()).trim();
                        out.put("Pack Size", packSize);
                        logger.info("Fallback extracted Packing Type: {} and Pack Size: {}", packType, packSize);
                    } else {
                        out.put("Packing Type", afterPackingType);
                        logger.info("Fallback extracted Packing Type: {}", afterPackingType);
                    }
                } else if (lineLower.contains("packing") && lineLower.contains("type")) {
                    String packingPattern = "(?i)packing\\s+type\\s+(.+?)(?=\\s+pack\\s+size|$)";
                    java.util.regex.Pattern pattern = java.util.regex.Pattern.compile(packingPattern);
                    java.util.regex.Matcher matcher = pattern.matcher(line);
                    if (matcher.find()) {
                        out.put("Packing Type", matcher.group(1).trim());
                        logger.info("Regex extracted Packing Type: {}", out.get("Packing Type"));
                    }
                }
            }

            if (!out.containsKey("Pack Size")) {
                if (line.startsWith("Pack Size ")) {
                    out.put("Pack Size", line.substring("Pack Size ".length()).trim());
                    logger.info("Fallback extracted Pack Size: {}", out.get("Pack Size"));
                } else if (lineLower.contains("pack") && lineLower.contains("size")) {
                    String sizePattern = "(?i)pack\\s+size\\s+(.+)";
                    java.util.regex.Pattern pattern = java.util.regex.Pattern.compile(sizePattern);
                    java.util.regex.Matcher matcher = pattern.matcher(line);
                    if (matcher.find()) {
                        out.put("Pack Size", matcher.group(1).trim());
                        logger.info("Regex extracted Pack Size: {}", out.get("Pack Size"));
                    }
                }
            }

            if (line.startsWith("Date:")) {
                String dateStr = line.substring("Date:".length()).trim();
                if (!out.containsKey("Check Date")) {
                    out.put("Check Date", dateStr);
                } else if (!out.containsKey("Approval Date")) {
                    out.put("Approval Date", dateStr);
                }
            }
        }
    }

    private void parseSecondTableRows(List<Row> rows, LinkedHashMap<String, TestResultDto> out) {
        float xSno = 0f, xTest = 120f, xResult = 320f, xSpec = 450f;

        for (Row r : rows) {
            String joined = r.cells.stream().map(c -> c.text).collect(Collectors.joining(" "));
            if (joined.contains("S.No.") && joined.contains("Test") && joined.contains("Result") && joined.contains("Specification")) {
                List<Cell> hc = new ArrayList<>(r.cells);
                hc.sort(Comparator.comparing(c -> c.x));
                for (Cell c : hc) {
                    String t = c.text.toLowerCase();
                    if (t.contains("s.no")) xSno = c.x;
                    else if (t.contains("test")) xTest = c.x;
                    else if (t.contains("result")) xResult = c.x;
                    else if (t.contains("spec")) xSpec = c.x;
                }
                break;
            }
        }
        float cut1 = (xSno + xTest) / 2f;
        float cut2 = (xTest + xResult) / 2f;
        float cut3 = (xResult + xSpec) / 2f;

        String sNoBuf = "", testBuf = "", resultBuf = "", specBuf = "";
        boolean inRow = false;

        for (Row r : rows) {
            String joinedLine = r.cells.stream().map(c -> c.text.trim()).collect(Collectors.joining(" "));
            if (joinedLine.isEmpty() || isFooterLine(joinedLine)) continue;
            if (joinedLine.contains("S.No.") && joinedLine.contains("Test") &&
                    joinedLine.contains("Result") && joinedLine.contains("Specification")) {
                continue;
            }

            List<String> snoTokens = new ArrayList<>(), testTokens = new ArrayList<>(),
                    resultTokens = new ArrayList<>(), specTokens = new ArrayList<>();
            for (Cell c : r.cells) {
                String t = c.text.trim();
                if (t.isEmpty()) continue;
                if (c.x <= cut1) snoTokens.add(t);
                else if (c.x <= cut2) testTokens.add(t);
                else if (c.x <= cut3) resultTokens.add(t);
                else specTokens.add(t);
            }

            String rawSnoStr = String.join(" ", snoTokens).trim();
            String snoStr = sanitizeSno(rawSnoStr);
            String testStr = String.join(" ", testTokens).trim();
            String resultStr = String.join(" ", resultTokens).trim();
            String specStr = String.join(" ", specTokens).trim();

            String trailingFromSno = trailingFromSnoIntoTest(rawSnoStr);
            if (!trailingFromSno.isEmpty()) {
                testStr = append(trailingFromSno, testStr);
            }

            boolean hasSnoToken = !snoStr.isEmpty();
            boolean isParent = snoStr.matches("^\\d+$");
            boolean hasValues = !(resultStr.isEmpty() && specStr.isEmpty());

            if (hasSnoToken) {
                if (inRow) {
                    boolean prevParentOnly = sNoBuf.matches("^\\d+$") && resultBuf.isEmpty() && specBuf.isEmpty();
                    if (!prevParentOnly || KEEP_PARENT_HEADERS) {
                        flushSecondTableRow(out, sNoBuf, testBuf, resultBuf, specBuf);
                    }
                    sNoBuf = testBuf = resultBuf = specBuf = "";
                    inRow = false;
                }

                sNoBuf = snoStr;
                testBuf = testStr;
                resultBuf = resultStr;
                specBuf = specStr;
                inRow = true;

                if (isParent && !hasValues && !KEEP_PARENT_HEADERS) {
                    sNoBuf = testBuf = resultBuf = specBuf = "";
                    inRow = false;
                }
            } else {
                if (!testStr.isEmpty()) testBuf = append(testBuf, testStr);
                if (!resultStr.isEmpty()) resultBuf = append(resultBuf, resultStr);
                if (!specStr.isEmpty()) specBuf = append(specBuf, specStr);
            }
        }

        if (inRow && !sNoBuf.isEmpty()) {
            boolean parentOnly = sNoBuf.matches("^\\d+$") && resultBuf.isEmpty() && specBuf.isEmpty();
            if (!parentOnly || KEEP_PARENT_HEADERS) {
                flushSecondTableRow(out, sNoBuf, testBuf, resultBuf, specBuf);
            }
        }
    }

    private void mapFirstTableToParsedData(LinkedHashMap<String, String> firstTable, ParsedPdfData parsedData) {
        parsedData.setProductName(firstTable.getOrDefault("Product Name", ""));
        parsedData.setProductCode(firstTable.getOrDefault("Product Code", ""));
        parsedData.setArNo(firstTable.getOrDefault("AR No.", ""));
        parsedData.setBatchNo(firstTable.getOrDefault("B.No.", ""));
        parsedData.setBatchSize(firstTable.getOrDefault("Batch Size", ""));
        parsedData.setMfgDate(firstTable.getOrDefault("Mfg Date", ""));
        parsedData.setExpDate(firstTable.getOrDefault("Exp.Date", ""));
        parsedData.setSpecification(firstTable.getOrDefault("Specification ID", ""));
        parsedData.setStorageCondition(firstTable.getOrDefault("Storage Condition", ""));
        parsedData.setSampleQty(firstTable.getOrDefault("Sample orientation", ""));
        parsedData.setReceivedDate(firstTable.getOrDefault("Schedule Date", ""));
        parsedData.setProtocolId(firstTable.getOrDefault("Protocol ID", ""));
        parsedData.setStpNo(firstTable.getOrDefault("STP No.", ""));
        parsedData.setSchedulePeriod(firstTable.getOrDefault("Schedule period", ""));
        parsedData.setPackingType(firstTable.getOrDefault("Packing Type", ""));
        parsedData.setPackSize(firstTable.getOrDefault("Pack Size", ""));
        parsedData.setRemarks(firstTable.getOrDefault("Remarks", ""));
        parsedData.setCheckedBy(firstTable.getOrDefault("Checked by", ""));
        parsedData.setApprovedBy(firstTable.getOrDefault("Approved by", ""));
        parsedData.setCheckDate(firstTable.getOrDefault("Check Date", ""));
        parsedData.setApprovalDate(firstTable.getOrDefault("Approval Date", ""));
        parsedData.setAnalysisStartDate("");
        parsedData.setAnalysisEndDate("");
    }

    private String before(String text, String marker) {
        int idx = text.indexOf(marker);
        if (idx < 0) return text;
        return text.substring(0, idx);
    }

    private String normalize(String text) {
        if (text == null) return "";
        String t = text.trim();
        t = t.replaceAll("[:\\-]+$", "");
        t = t.replaceAll("\\s+", " ");
        t = t.replaceAll("\\(\\s+", "(").replaceAll("\\s+\\)", ")");
        return t;
    }

    private String stripFooterFragments(String text) {
        if (text == null) return "";
        String t = text;
        t = t.replaceAll("\\s*Remarks:.*$", "");
        t = t.replaceAll("\\s*Checked by.*$", "");
        t = t.replaceAll("\\s*Approved by.*$", "");
        t = t.replaceAll("\\s*Date:.*$", "");
        return t.trim();
    }

    private boolean isFooterLine(String line) {
        String l = line.trim();
        return l.startsWith("Remarks")
                || l.contains("Checked by")
                || l.contains("Approved by")
                || l.matches(".*\\bDate:.*");
    }

    private String append(String base, String add) {
        String a = (add == null) ? "" : add.trim();
        if (a.isEmpty()) return base == null ? "" : base;
        if (base == null || base.isEmpty()) return a;
        return base + " " + a;
    }

    private void flushSecondTableRow(LinkedHashMap<String, TestResultDto> out,
                                     String sNo, String test, String result, String spec) {
        String s = normalize(sNo);
        String t = stripFooterFragments(normalize(test));
        String r = stripFooterFragments(normalize(result));
        String p = stripFooterFragments(normalize(spec));

        TestResultDto rec = new TestResultDto();
        rec.setSNo(s);
        rec.setTest(t);
        rec.setResult(r);
        rec.setSpecification(p);

        String key = rec.getSNo() + " - " + rec.getTest();
        int counter = 1;
        String uniqueKey = key;
        while (out.containsKey(uniqueKey)) uniqueKey = key + " #" + (++counter);
        out.put(uniqueKey, rec);
    }

    private String sanitizeSno(String s) {
        if (s == null) return "";
        String[] parts = s.trim().split("\\s+");
        for (String p : parts) {
            if (p.matches("^(\\d+)(?:\\.\\d+)?$")) return p;
        }
        return "";
    }

    private String trailingFromSnoIntoTest(String s) {
        if (s == null) return "";
        String[] parts = s.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        boolean firstNumFound = false;
        for (String p : parts) {
            if (!firstNumFound && p.matches("^(\\d+)(?:\\.\\d+)?$")) {
                firstNumFound = true;
                continue;
            }
            if (firstNumFound) {
                if (sb.length() > 0) sb.append(' ');
                sb.append(p);
            }
        }
        return sb.toString();
    }
}
