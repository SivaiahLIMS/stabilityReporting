# Deployment Guide - Stability COA Report System

## Overview
This guide covers deploying the Stability COA Report application to Docker and Kubernetes environments across CIT, UAT, and Production.

## Architecture
- **Frontend**: React + Vite + Nginx
- **Backend**: Spring Boot (Java 17)
- **Database**: PostgreSQL (Supabase)

## Domain Configuration
- **Production**: `siaspharmasolutions.com` / `www.siaspharmasolutions.com`
- **UAT**: `uat.siaspharmasolutions.com`
- **CIT**: `cit.siaspharmasolutions.com`

---

## Prerequisites

### Required Tools
- Docker (>= 20.10)
- Docker Compose (>= 2.0)
- kubectl (>= 1.24)
- Kubernetes cluster with Ingress Controller
- cert-manager for SSL certificates
- Access to container registry

### Environment Variables
Create `.env` files for each environment:

```bash
# .env.prod
ENVIRONMENT=prod
DB_URL=jdbc:postgresql://your-prod-db-host:5432/stability_coa_prod
DB_USERNAME=your_prod_username
DB_PASSWORD=your_prod_password
JWT_SECRET=your_prod_jwt_secret_min_256_bits
JWT_EXPIRATION=86400000

# .env.uat
ENVIRONMENT=uat
DB_URL=jdbc:postgresql://your-uat-db-host:5432/stability_coa_uat
DB_USERNAME=your_uat_username
DB_PASSWORD=your_uat_password
JWT_SECRET=your_uat_jwt_secret
JWT_EXPIRATION=86400000

# .env.cit
ENVIRONMENT=cit
DB_URL=jdbc:postgresql://your-cit-db-host:5432/stability_coa_cit
DB_USERNAME=your_cit_username
DB_PASSWORD=your_cit_password
JWT_SECRET=your_cit_jwt_secret
JWT_EXPIRATION=86400000
```

---

## Docker Deployment

### 1. Build Docker Images

#### Build Frontend
```bash
docker build -t stability-coa-frontend:latest -f Dockerfile.frontend .
```

#### Build Backend
```bash
docker build -t stability-coa-backend:latest -f Dockerfile.backend .
```

### 2. Tag Images for Registry
```bash
# Replace 'your-registry' with your actual registry
docker tag stability-coa-frontend:latest your-registry/stability-coa-frontend:latest
docker tag stability-coa-backend:latest your-registry/stability-coa-backend:latest

# For environment-specific tags
docker tag stability-coa-frontend:latest your-registry/stability-coa-frontend:prod
docker tag stability-coa-frontend:latest your-registry/stability-coa-frontend:uat
docker tag stability-coa-frontend:latest your-registry/stability-coa-frontend:cit
```

### 3. Push to Registry
```bash
docker push your-registry/stability-coa-frontend:latest
docker push your-registry/stability-coa-backend:latest

# Environment-specific
docker push your-registry/stability-coa-frontend:prod
docker push your-registry/stability-coa-frontend:uat
docker push your-registry/stability-coa-frontend:cit
```

### 4. Run with Docker Compose

#### Production
```bash
docker-compose --env-file .env.prod up -d
```

#### UAT
```bash
docker-compose --env-file .env.uat up -d
```

#### CIT
```bash
docker-compose --env-file .env.cit up -d
```

### 5. Verify Deployment
```bash
# Check running containers
docker ps

# View logs
docker-compose logs -f

# Check backend health
curl http://localhost:8080/actuator/health

# Check frontend
curl http://localhost:80
```

---

## Kubernetes Deployment

### 1. Setup DNS Records
Configure your DNS to point to your Kubernetes cluster's load balancer:

```
# A Records
siaspharmasolutions.com          →  [Your-K8s-LoadBalancer-IP]
www.siaspharmasolutions.com      →  [Your-K8s-LoadBalancer-IP]
uat.siaspharmasolutions.com      →  [Your-K8s-LoadBalancer-IP]
cit.siaspharmasolutions.com      →  [Your-K8s-LoadBalancer-IP]
```

### 2. Install Prerequisites

#### Install NGINX Ingress Controller
```bash
kubectl apply -f https://raw.githubusercontent.com/kubernetes/ingress-nginx/controller-v1.8.1/deploy/static/provider/cloud/deploy.yaml
```

#### Install cert-manager (for SSL)
```bash
kubectl apply -f https://github.com/cert-manager/cert-manager/releases/download/v1.13.0/cert-manager.yaml
```

#### Create ClusterIssuer for Let's Encrypt
```bash
cat <<EOF | kubectl apply -f -
apiVersion: cert-manager.io/v1
kind: ClusterIssuer
metadata:
  name: letsencrypt-prod
spec:
  acme:
    server: https://acme-v02.api.letsencrypt.org/directory
    email: admin@siaspharmasolutions.com
    privateKeySecretRef:
      name: letsencrypt-prod
    solvers:
    - http01:
        ingress:
          class: nginx
EOF
```

### 3. Create Namespaces
```bash
kubectl apply -f k8s/namespace.yaml
```

### 4. Deploy to Production

#### Create Secrets
```bash
kubectl create secret generic db-secrets \
  --from-literal=DB_URL='jdbc:postgresql://your-prod-db:5432/stability_coa' \
  --from-literal=DB_USERNAME='prod_user' \
  --from-literal=DB_PASSWORD='prod_password' \
  --from-literal=JWT_SECRET='your-prod-jwt-secret' \
  -n stability-coa-prod
```

#### Apply Configurations
```bash
# Apply ConfigMap
kubectl apply -f k8s/prod/configmap.yaml

# Deploy Backend
kubectl apply -f k8s/prod/backend-deployment.yaml

# Deploy Frontend
kubectl apply -f k8s/prod/frontend-deployment.yaml

# Create Ingress
kubectl apply -f k8s/prod/ingress.yaml
```

#### Verify Deployment
```bash
# Check pods
kubectl get pods -n stability-coa-prod

# Check services
kubectl get svc -n stability-coa-prod

# Check ingress
kubectl get ingress -n stability-coa-prod

# View logs
kubectl logs -f deployment/backend -n stability-coa-prod
kubectl logs -f deployment/frontend -n stability-coa-prod
```

### 5. Deploy to UAT

```bash
# Create namespace and secrets
kubectl create secret generic db-secrets \
  --from-literal=DB_URL='jdbc:postgresql://your-uat-db:5432/stability_coa_uat' \
  --from-literal=DB_USERNAME='uat_user' \
  --from-literal=DB_PASSWORD='uat_password' \
  --from-literal=JWT_SECRET='your-uat-jwt-secret' \
  -n stability-coa-uat

# Update deployment files to use UAT namespace
# Then apply
kubectl apply -f k8s/uat/ -n stability-coa-uat
```

### 6. Deploy to CIT

```bash
# Create namespace and secrets
kubectl create secret generic db-secrets \
  --from-literal=DB_URL='jdbc:postgresql://your-cit-db:5432/stability_coa_cit' \
  --from-literal=DB_USERNAME='cit_user' \
  --from-literal=DB_PASSWORD='cit_password' \
  --from-literal=JWT_SECRET='your-cit-jwt-secret' \
  -n stability-coa-cit

# Apply configurations
kubectl apply -f k8s/cit/ -n stability-coa-cit
```

---

## Accessing Applications

### Production
- **Web**: https://siaspharmasolutions.com
- **Alt**: https://www.siaspharmasolutions.com
- **API**: https://siaspharmasolutions.com/api

### UAT
- **Web**: https://uat.siaspharmasolutions.com
- **API**: https://uat.siaspharmasolutions.com/api

### CIT
- **Web**: https://cit.siaspharmasolutions.com
- **API**: https://cit.siaspharmasolutions.com/api

---

## Scaling

### Scale Deployments
```bash
# Scale backend in production
kubectl scale deployment backend --replicas=5 -n stability-coa-prod

# Scale frontend
kubectl scale deployment frontend --replicas=3 -n stability-coa-prod
```

### Auto-scaling (HPA)
```bash
kubectl autoscale deployment backend \
  --cpu-percent=70 \
  --min=2 \
  --max=10 \
  -n stability-coa-prod
```

---

## Monitoring

### View Logs
```bash
# Backend logs
kubectl logs -f deployment/backend -n stability-coa-prod

# Frontend logs
kubectl logs -f deployment/frontend -n stability-coa-prod

# All pods in namespace
kubectl logs -l app=stability-coa -n stability-coa-prod --all-containers=true
```

### Check Health
```bash
# Backend health
kubectl port-forward svc/backend 8080:8080 -n stability-coa-prod
curl http://localhost:8080/actuator/health

# Pod status
kubectl get pods -n stability-coa-prod -o wide

# Describe pod for troubleshooting
kubectl describe pod <pod-name> -n stability-coa-prod
```

---

## Rollback

### Kubernetes Rollback
```bash
# View deployment history
kubectl rollout history deployment/backend -n stability-coa-prod

# Rollback to previous version
kubectl rollout undo deployment/backend -n stability-coa-prod

# Rollback to specific revision
kubectl rollout undo deployment/backend --to-revision=2 -n stability-coa-prod
```

### Docker Rollback
```bash
# Stop current containers
docker-compose down

# Pull previous version
docker pull your-registry/stability-coa-backend:previous-tag

# Update docker-compose.yml with previous tag
# Then restart
docker-compose up -d
```

---

## Backup and Restore

### Database Backup
```bash
# Backup production database
kubectl run pg-dump --rm -it --restart=Never \
  --image=postgres:15 \
  --env="PGPASSWORD=$DB_PASSWORD" \
  -- pg_dump -h your-db-host -U your-db-user -d stability_coa_prod > backup.sql
```

### Restore Database
```bash
# Restore from backup
kubectl run pg-restore --rm -it --restart=Never \
  --image=postgres:15 \
  --env="PGPASSWORD=$DB_PASSWORD" \
  -- psql -h your-db-host -U your-db-user -d stability_coa_prod < backup.sql
```

---

## Troubleshooting

### Common Issues

#### Pods Not Starting
```bash
# Check events
kubectl get events -n stability-coa-prod --sort-by='.lastTimestamp'

# Check pod status
kubectl describe pod <pod-name> -n stability-coa-prod

# Check logs
kubectl logs <pod-name> -n stability-coa-prod
```

#### Database Connection Issues
```bash
# Test database connectivity from pod
kubectl run -it --rm debug --image=postgres:15 --restart=Never -- \
  psql -h your-db-host -U your-db-user -d stability_coa_prod
```

#### SSL Certificate Issues
```bash
# Check certificate status
kubectl get certificate -n stability-coa-prod

# Describe certificate
kubectl describe certificate siaspharmasolutions-tls -n stability-coa-prod

# Check cert-manager logs
kubectl logs -n cert-manager deployment/cert-manager
```

#### Ingress Not Working
```bash
# Check ingress
kubectl get ingress -n stability-coa-prod

# Describe ingress
kubectl describe ingress stability-coa-ingress -n stability-coa-prod

# Check nginx ingress logs
kubectl logs -n ingress-nginx deployment/ingress-nginx-controller
```

---

## Security Best Practices

1. **Never commit secrets** to version control
2. Use Kubernetes Secrets for sensitive data
3. Enable RBAC on Kubernetes cluster
4. Use non-root containers (already configured)
5. Regularly update base images
6. Enable Pod Security Policies
7. Use network policies to restrict traffic
8. Regular security scans of images
9. Rotate JWT secrets periodically
10. Monitor access logs

---

## CI/CD Integration

### GitLab CI Example
```yaml
stages:
  - build
  - push
  - deploy

build:
  stage: build
  script:
    - docker build -t $CI_REGISTRY_IMAGE/frontend:$CI_COMMIT_SHA -f Dockerfile.frontend .
    - docker build -t $CI_REGISTRY_IMAGE/backend:$CI_COMMIT_SHA -f Dockerfile.backend .

push:
  stage: push
  script:
    - docker push $CI_REGISTRY_IMAGE/frontend:$CI_COMMIT_SHA
    - docker push $CI_REGISTRY_IMAGE/backend:$CI_COMMIT_SHA

deploy-prod:
  stage: deploy
  only:
    - main
  script:
    - kubectl set image deployment/backend backend=$CI_REGISTRY_IMAGE/backend:$CI_COMMIT_SHA -n stability-coa-prod
    - kubectl set image deployment/frontend frontend=$CI_REGISTRY_IMAGE/frontend:$CI_COMMIT_SHA -n stability-coa-prod
```

---

## Support

For deployment issues, contact:
- **Email**: admin@siaspharmasolutions.com
- **Documentation**: Check SETUP_INSTRUCTIONS.md for initial setup

## Version
- **Document Version**: 1.0
- **Last Updated**: December 2025
