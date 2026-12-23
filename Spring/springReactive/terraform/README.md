# Terraform para EKS clásico

[Manual AWS](../docs/aws.md) · [Administración del Deployment](kubernetes/README.md) · [Volver al proyecto](../README.md)

| Archivo | Responsabilidad |
| --- | --- |
| [providers.tf](providers.tf), [variables.tf](variables.tf), [locals.tf](locals.tf), [outputs.tf](outputs.tf) | Proveedores, entradas, valores compartidos y salidas de la raíz AWS |
| [red.tf](red.tf) | VPC, subredes, rutas y acceso desde los nodos a la base de datos |
| [eks.tf](eks.tf) | EKS clásico, grupo de nodos EC2, roles y Pod Identity |
| [ecr.tf](ecr.tf), [aurora.tf](aurora.tf) | Registro privado de imágenes y PostgreSQL |
| [mensajeria.tf](mensajeria.tf), [observabilidad.tf](observabilidad.tf) | SQS, Lambda, DLQ, registros, métricas y alarmas |
| [kubernetes/](kubernetes/README.md) | Segunda raíz de Terraform para el Deployment y el Service |

El [`terraform.tfvars`](terraform.tfvars) local ya existe y Terraform lo lee al planificar. Contiene el perfil, la región, el CIDR de acceso y la capacidad EC2. Para preparar otro entorno, usa [terraform.tfvars.example](terraform.tfvars.example) como plantilla. Git ignora los archivos de valores locales y conserva las definiciones y el bloqueo de proveedores.

Ejecuta desde `springReactive/terraform`.

```powershell
terraform init
terraform fmt -check -recursive
terraform validate
terraform plan -out=infraestructura.tfplan
```

El [manual de AWS](../docs/aws.md) sigue el orden de dependencias. Primero va la infraestructura, después la imagen en ECR, luego el contexto y el Secret de Kubernetes, y al final el despliegue de la aplicación.
