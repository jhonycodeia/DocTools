# Despliegue del microservicio en EKS

[Infraestructura AWS](../README.md) · [Guía de despliegue](../../docs/aws.md#3-desplegar-y-verificar-los-tres-pods)

| Archivo | Responsabilidad |
| --- | --- |
| [providers.tf](providers.tf) | Conecta al contexto de Kubernetes y lee las salidas de AWS |
| [variables.tf](variables.tf) y [terraform.tfvars](terraform.tfvars) | Declaran y configuran el contexto, la ubicación del estado y las tres réplicas |
| [deployment.tf](deployment.tf) | ServiceAccount, imagen, réplicas, sondas y Secret de Aurora |
| [service.tf](service.tf) | Service ClusterIP para acceder a la aplicación dentro del clúster |
| [preparar-secreto.ps1](preparar-secreto.ps1) | Prepara el namespace y copia el secreto al contexto verificado |
| [deployment.tftest.hcl](tests/deployment.tftest.hcl) | Comprueba el Deployment con el proveedor simulado |

Con el clúster configurado y la imagen publicada en ECR, ejecuta desde `springReactive/`.

```powershell
terraform -chdir=terraform/kubernetes init
terraform -chdir=terraform/kubernetes validate
terraform -chdir=terraform/kubernetes test
terraform -chdir=terraform/kubernetes plan -out=deployment.tfplan
```

Sigue el [manual AWS](../../docs/aws.md#3-desplegar-y-verificar-los-tres-pods) para preparar las credenciales antes de aplicar y verificar las réplicas después.

## Operar los pods

```powershell
$ctx = 'spring-reactive-lab'
kubectl --context $ctx get nodes -o wide
kubectl --context $ctx -n spring-reactive get deployment,pods,svc -o wide
kubectl --context $ctx -n spring-reactive describe deployment spring-reactive
kubectl --context $ctx -n spring-reactive logs -l app=spring-reactive --prefix --tail=50
kubectl --context $ctx -n spring-reactive rollout status deployment/spring-reactive
```

Para reiniciar las réplicas usa `kubectl --context $ctx -n spring-reactive rollout restart deployment/spring-reactive`. Para probar un escalado temporal usa `kubectl --context $ctx -n spring-reactive scale deployment/spring-reactive --replicas=4`. El siguiente `apply` de Kubernetes usa el valor de `replicas` del archivo local. El tamaño del grupo EC2 se controla desde las variables de la raíz AWS.
