# Desplegar y verificar EKS clásico en AWS

[Volver al README](../README.md) · [Archivos Terraform](../terraform/README.md) · [SQS y Lambda](mensajeria.md)

La infraestructura usa **EKS clásico con un grupo administrado de instancias EC2**. El archivo [`terraform.tfvars`](../terraform/terraform.tfvars) configura el perfil `default`, la región `us-east-1` y dos nodos `t3.medium` bajo demanda. El [Deployment](../terraform/kubernetes/deployment.tf) tiene tres réplicas y puedes administrarlas con `kubectl`.

| Capa | Recursos | Verificación |
| --- | --- | --- |
| Red | VPC, subredes de cómputo en dos zonas y subredes privadas para Aurora | Nodos listos, acceso al API de Kubernetes desde el CIDR autorizado y tráfico interno a PostgreSQL |
| EKS | Plano de control, nodos EC2 y Pod Identity | Clúster `ACTIVE`, grupo EC2 `ACTIVE` y nodos `Ready` |
| Aplicación | Imagen inmutable en ECR, ServiceAccount, Deployment y Service ClusterIP | Deployment `3/3` y HTTP por `port-forward` |
| Aurora | PostgreSQL Serverless v2, escritor privado, TLS y credenciales en Secrets Manager | Estado `available`, CRUD y rollback desde la API |
| SQS y Lambda | Cola Standard, función consumidora, DLQ y alarma | HTTP 202, registro del evento y mensaje inválido en DLQ |
| CloudWatch | Métricas de la aplicación, logs de EKS y Lambda, panel y alarmas | Series con datos y alarmas evaluadas |

Los nodos tienen salida a Internet para obtener la imagen y acceder a las API de AWS. El endpoint público de Kubernetes permite tu CIDR de operador y el endpoint privado atiende dentro de la VPC. El Service de la aplicación es interno. Aurora tiene subredes privadas y el cliente R2DBC verifica el certificado y el nombre del escritor.

## 1. Revisar las variables y el plan

Ejecuta desde `springReactive/` con Terraform, AWS CLI v2, Docker y `kubectl`. El `terraform.tfvars` de esta máquina ya existe. Ajusta `cidrs_acceso` si cambias de red o VPN.

```powershell
$env:AWS_PROFILE = 'default'
aws sts get-caller-identity
terraform -chdir=terraform init
terraform -chdir=terraform fmt -check -recursive
terraform -chdir=terraform validate
terraform -chdir=terraform plan -out=infraestructura.tfplan
```

Cuando decidas aprovisionar el laboratorio, revisa el plan y ejecuta `terraform -chdir=terraform apply infraestructura.tfplan`. En ese momento empiezan a generar cargos recursos como EKS, EC2 y Aurora.

## 2. Publicar la imagen en ECR

Después de aprovisionar ECR, lee la referencia completa del estado. Así el nombre y la etiqueta coinciden con el Deployment.

```powershell
$region = terraform -chdir=terraform output -raw region
$repo = terraform -chdir=terraform output -raw ecr_url
$imagen = terraform -chdir=terraform output -raw imagen
$registry = ($repo -split '/')[0]
aws ecr get-login-password --region $region | docker login --username AWS --password-stdin $registry
docker build --platform linux/amd64 -t $imagen .
docker push $imagen
```

Para actualizar la aplicación, elige una nueva `imagen_tag` en el archivo de variables, actualiza el estado de infraestructura, publícala y vuelve a aplicar la raíz de Kubernetes.

## 3. Desplegar y verificar los tres pods

Comprueba primero el clúster, el grupo de nodos y el agente de identidad.

```powershell
$eks = terraform -chdir=terraform output -raw eks_cluster
$grupo = terraform -chdir=terraform output -raw eks_grupo_nodos
$contexto = 'spring-reactive-lab'
aws eks describe-cluster --region $region --name $eks --query 'cluster.status'
aws eks describe-nodegroup --region $region --cluster-name $eks --nodegroup-name $grupo `
  --query 'nodegroup.{estado:status,capacidad:capacityType,tipo:instanceTypes,escala:scalingConfig}'
aws eks update-kubeconfig --region $region --name $eks --alias $contexto
kubectl --context $contexto get nodes -o wide
kubectl --context $contexto -n kube-system rollout status daemonset/eks-pod-identity-agent
```

El script compara el endpoint de kubeconfig con el de Terraform antes de copiar las credenciales de Aurora al Secret del clúster. Necesitas permiso para leer ese secreto en AWS.

```powershell
.\terraform\kubernetes\preparar-secreto.ps1 -Contexto $contexto
terraform -chdir=terraform/kubernetes init
terraform -chdir=terraform/kubernetes validate
terraform -chdir=terraform/kubernetes test
terraform -chdir=terraform/kubernetes plan -out=deployment.tfplan
```

Revisa el plan de Kubernetes. Para crear el ServiceAccount, el Deployment y el Service, ejecuta `terraform -chdir=terraform/kubernetes apply deployment.tfplan`. Después verifica las tres réplicas.

```powershell
kubectl --context $contexto -n spring-reactive rollout status deployment/spring-reactive --timeout=5m
kubectl --context $contexto -n spring-reactive get deployment,pods,svc -o wide
kubectl --context $contexto -n spring-reactive port-forward svc/spring-reactive 8082:8080
```

Espera `READY 3/3`. En otra terminal, verifica la salud HTTP y la orquestación.

```powershell
$base = 'http://127.0.0.1:8082'
curl.exe -fsS "$base/actuator/health"
curl.exe -fsS "$base/api/orquestacion/estricto"
```

## 4. Verificar Aurora, SQS, Lambda y CloudWatch

```powershell
$region = terraform -chdir=terraform output -raw region
$eks = terraform -chdir=terraform output -raw eks_cluster
$aurora = terraform -chdir=terraform output -raw aurora_cluster
aws rds describe-db-clusters --region $region --db-cluster-identifier $aurora `
  --query 'DBClusters[0].{estado:Status,motor:Engine,version:EngineVersion,cifrado:StorageEncrypted}'
$body = @{ nombre = "AWS-$(Get-Random)"; precio = 12.50 } | ConvertTo-Json
$producto = Invoke-RestMethod -Method Post "$base/api/productos" -ContentType 'application/json' -Body $body
curl.exe -fsS "$base/api/productos/$($producto.id)"
curl.exe -si -X DELETE "$base/api/productos/$($producto.id)"
```

Confirma un escritor `available`, un producto consultable y DELETE 204. El [ejercicio del lote](api.md#productos-con-postgresql) comprueba el rollback con HTTP 409. Usa el [ejercicio de SQS y Lambda](mensajeria.md#probar-en-aws) para seguir un evento y comprobar que un mensaje inválido llega a la DLQ.

```powershell
$namespace = terraform -chdir=terraform output -raw cloudwatch_namespace
$logsEks = terraform -chdir=terraform output -raw eks_logs
foreach ($intento in 1..8) {
    curl.exe -s "$base/api/observabilidad/operacion?fallback=true"
}
aws cloudwatch list-metrics --region $region --namespace $namespace
aws cloudwatch describe-alarms --region $region --alarm-name-prefix $eks
aws logs tail $logsEks --region $region --since 10m
```

Después de que CloudWatch publique e indexe el intervalo, revisa el panel `spring-reactive-lab`, la alarma de fallback y la de la cola de fallidos. El grupo de EKS muestra registros del plano de control. Los registros Java se consultan con `kubectl logs`.

## 5. Administrar y diagnosticar Kubernetes

Usa las operaciones del [manual de Kubernetes](../terraform/kubernetes/README.md#operar-los-pods) para inspeccionar pods, reiniciar el Deployment o ajustar las réplicas. Usa `terraform/terraform.tfvars` para cambiar la capacidad EC2 y `terraform/kubernetes/terraform.tfvars` para fijar el tamaño deseado de la aplicación.

| Síntoma | Comprobación |
| --- | --- |
| El API de Kubernetes no responde | Comprueba el CIDR de la red actual, la región y el contexto de kubeconfig |
| `ImagePullBackOff` | Confirma la etiqueta en ECR y los permisos de lectura del grupo de nodos |
| `CreateContainerConfigError` | Verifica que exista `spring-reactive-db` en el namespace `spring-reactive` |
| Spring no conecta a Aurora | Revisa su log, el estado del escritor y la vigencia del Secret |
| SQS o CloudWatch devuelven `AccessDenied` | Revisa el agente y la asociación Pod Identity del ServiceAccount |

Tras una rotación de la contraseña de Aurora, vuelve a ejecutar `preparar-secreto.ps1` y reinicia el Deployment. Si retiras el laboratorio, elimina primero el despliegue de Kubernetes. Para retirar Aurora, cambia la protección de eliminación en una aplicación separada y revisa el plan de destrucción. El clúster está configurado para dejar un snapshot final.

Referencias de [grupos de nodos administrados](https://docs.aws.amazon.com/eks/latest/userguide/managed-node-groups.html), [endpoint de Kubernetes](https://docs.aws.amazon.com/eks/latest/userguide/cluster-endpoint.html), [EKS Pod Identity](https://docs.aws.amazon.com/eks/latest/userguide/pod-id-association.html) y [TLS de Aurora](https://docs.aws.amazon.com/AmazonRDS/latest/AuroraUserGuide/UsingWithRDS.SSL.html).
