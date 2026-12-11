# Comandos Terraform y apuntes del curso

> Referencia organizada a partir de las notas originales. Las salidas de ejemplo son inventadas para mostrar el formato esperado; no se ejecutaron comandos ni se desplegó infraestructura.

## Tabla de contenido

- [Antes de empezar](#antes-de-empezar)
- [1. Inicializar el directorio](#1-inicializar-el-directorio)
- [2. Crear y revisar un plan](#2-crear-y-revisar-un-plan)
- [3. Aplicar cambios](#3-aplicar-cambios)
- [4. Destruir recursos](#4-destruir-recursos)
- [5. Mostrar estado y providers](#5-mostrar-estado-y-providers)
- [6. Formatear y validar](#6-formatear-y-validar)
- [7. Variables de entorno y archivos](#7-variables-de-entorno-y-archivos)
- [8. Consultar outputs](#8-consultar-outputs)
- [9. Ver dependencias con Graphviz](#9-ver-dependencias-con-graphviz)
- [10. Administrar el estado](#10-administrar-el-estado)
- [11. Forzar o cancelar un reemplazo](#11-forzar-o-cancelar-un-reemplazo)
- [12. Importar infraestructura existente](#12-importar-infraestructura-existente)
- [13. Usar workspaces](#13-usar-workspaces)
- [14. Probar expresiones en la consola](#14-probar-expresiones-en-la-consola)
- [15. Depurar con logs](#15-depurar-con-logs)
- [16. Herramientas complementarias](#16-herramientas-complementarias)
- [17. Usar el módulo externo del curso](#17-usar-el-módulo-externo-del-curso)
- [18. Conectarse por SSH](#18-conectarse-por-ssh)

## Antes de empezar

Terraform trabaja sobre el módulo del directorio actual. Cada laboratorio tiene su propia configuración y estado. Entra al laboratorio que quieres usar:

```powershell
Set-Location Lab_2
```

Desde la raíz del proyecto también puedes señalar el directorio con la opción global -chdir:

```powershell
terraform -chdir=Lab_2 plan
```

Los comandos de abajo suponen que ya estás dentro de Lab_2. Repite los pasos desde Lab_1 o Lab_3 cuando corresponda. Antes de cambiar recursos, confirma la cuenta AWS, región y workspace.

## 1. Inicializar el directorio

### Descargar providers y preparar el módulo

```console
terraform init
```

Inicializa el directorio de trabajo, descarga providers y módulos, y prepara el backend. Se ejecuta la primera vez y después de cambiar providers, módulos o backend. Es seguro repetirlo. También crea la caché local .terraform/.

**Resultado ilustrativo:**

```text
Initializing provider plugins...
- Installing hashicorp/aws v6.71.0...
Terraform has been successfully initialized!
```

### Buscar actualizaciones

```console
terraform init -upgrade
```

La opción -upgrade busca versiones más nuevas que respeten las restricciones de la configuración. Puede cambiar las versiones del archivo .terraform.lock.hcl. Revisa ese cambio; no es necesario ejecutar esta variante cada vez.

## 2. Crear y revisar un plan

terraform plan compara configuración, state e infraestructura y muestra los cambios propuestos. No aplica los cambios.

### Plan normal

```console
terraform plan
```

**Resultado inventado:**

```text
Plan: 5 to add, 0 to change, 0 to destroy.
```

### Guardar un plan

```console
terraform plan -out=s3.plan
```

Guarda el plan calculado para revisarlo o aplicarlo después. Representa decisiones basadas en la configuración y el estado de ese momento; si alguno cambia, genera un plan nuevo. Los archivos de plan pueden incluir información sensible, así que no los subas al repositorio.

Para revisar un plan guardado:

```console
terraform show s3.plan
```

### Asignar una variable en la línea de comandos

```console
terraform plan -var='ohio_cidr=10.20.0.0/16'
```

-var recibe la forma nombre=valor y reemplaza esa entrada solo para esta ejecución. No pongas secretos en la línea de comandos: pueden quedar en el historial del shell.

### Leer variables desde un archivo

```console
terraform plan -var-file=jhony.tfvars
```

-var-file carga varias variables de un archivo .tfvars. El archivo debe corresponder a variables declaradas en la configuración. Evita versionar archivos con datos propios o secretos.

### Limitar el plan a un recurso

```console
terraform plan -target=aws_subnet.public_subnet
```

-target limita el plan al recurso indicado y sus dependencias. Resérvalo para recuperación o diagnóstico; no es un método normal para ordenar recursos y puede dejar cambios pendientes fuera del objetivo.

### Planificar un reemplazo

```console
terraform plan -replace=aws_instance.public_instance
```

-replace solicita destruir y crear de nuevo la instancia indicada. Revisa el plan antes de aplicar: puede interrumpir el servicio o cambiar atributos como la IP.

## 3. Aplicar cambios

### Flujo interactivo

```console
terraform apply
```

Terraform vuelve a calcular el plan, lo muestra y pide autorización. Revisa las destrucciones, reemplazos, recursos de AWS y costos antes de confirmar.

**Resultado inventado:**

```text
Apply complete! Resources: 5 added, 0 changed, 0 destroyed.
```

### Aplicar un plan guardado

```console
terraform apply s3.plan
```

Aplica las decisiones del archivo guardado. Al entregar un plan, Terraform no pide otra confirmación interactiva. Inspecciona el plan con terraform show s3.plan antes de aplicarlo.

### Aplicar sin confirmación

```console
terraform apply -auto-approve
```

-auto-approve omite la pregunta de confirmación. Úsalo en automatizaciones con controles de revisión y permisos adecuados. En las notas originales aparecía --auto-aprove=true; tiene errores de escritura. La opción correcta es -auto-approve.

### Aplicar con -target o -replace

```console
terraform apply -target=aws_subnet.public_subnet
terraform apply -replace=aws_instance.public_instance
```

El primer comando aplica un plan parcial para el recurso apuntado y sus dependencias. El segundo reemplaza la instancia aunque no haya un cambio que lo requiera. Revisa el plan antes; después de un -target, ejecuta un plan normal para ver si quedan cambios pendientes.

## 4. Destruir recursos

```console
terraform destroy
```

Destruye los recursos administrados por el state actual y pide confirmación. No elimina los archivos .tf, el plan ni los datos locales. Antes de aprobar, confirma laboratorio, cuenta AWS, región y workspace.

Para previsualizar la destrucción:

```console
terraform plan -destroy
```

La nota original decía que destroy elimina “el plan y archivos”. La explicación correcta es que destruye la infraestructura administrada; la configuración Terraform permanece.

## 5. Mostrar estado y providers

### Mostrar el estado actual

```console
terraform show
```

Muestra recursos y valores guardados en el state actual.

### Mostrar un plan como JSON

```console
terraform show -json s3.plan
```

-json genera salida para herramientas. Puede incluir valores sensibles del state o plan; protégela como información confidencial.

### Mostrar una dirección específica

```console
terraform state show aws_instance.public_instance
```

Para consultar un recurso específico usa state show y una dirección Terraform. El comando terraform show no acepta una dirección de recurso como argumento para filtrarlo; ese ejemplo de las notas originales no es correcto.

**Salida inventada:**

```text
# aws_instance.public_instance:
resource "aws_instance" "public_instance" {
    id            = "i-0123456789abcdef0"
    instance_type = "t3.micro"
    public_ip     = "54.123.45.67"
}
```

### Ver providers requeridos

```console
terraform providers
```

Muestra los providers que requiere el módulo y sus módulos hijos. No lista los recursos que fueron creados.

**Salida inventada:**

```text
Providers required by configuration:
.
├── provider[registry.terraform.io/hashicorp/aws]
└── provider[registry.terraform.io/hashicorp/random]
```

## 6. Formatear y validar

### Formatear los archivos

```console
terraform fmt
terraform fmt local.tf
terraform fmt -recursive
```

fmt aplica el formato estándar de Terraform. Puede recibir un archivo específico; -recursive recorre subdirectorios.

Para comprobar el formato sin modificar archivos:

```console
terraform fmt -check -recursive
```

Muestra los archivos que necesitan formato si encuentra diferencias.

### Validar la configuración

```console
terraform validate
```

Valida la sintaxis y consistencia interna del módulo actual. No verifica credenciales ni confirma que AWS permita crear los recursos.

**Resultado inventado:**

```text
Success! The configuration is valid.
```

validate no recibe un archivo .tf individual. Por eso terraform validate local.tf no es válido; validate comprueba el módulo completo.

## 7. Variables de entorno y archivos

### Asignar una variable de Terraform con Bash

Las variables de entorno que comienzan por TF_VAR_ se asignan a variables de entrada de Terraform:

```bash
export TF_VAR_virginia_cidr="10.10.0.0/16"
```

Para quitar la variable de la sesión:

```bash
unset TF_VAR_virginia_cidr
```

Estos dos comandos son para Bash. En PowerShell se usa la sintaxis del entorno propia de PowerShell.

### Archivos que Terraform carga automáticamente

```text
terraform.tfvars
terraform.tfvars.json
*.auto.tfvars
*.auto.tfvars.json
```

Terraform carga automáticamente estos nombres si están en el directorio del módulo. También puedes seleccionar un archivo con -var-file. Evita subir archivos que contengan credenciales o valores particulares; para compartir ejemplos, usa una plantilla como dev.example.tfvars.

## 8. Consultar outputs

```console
terraform output
terraform output linux_public_ip
```

El primer comando imprime todos los outputs del módulo raíz guardados en el estado. El segundo solicita solo linux_public_ip. El output debe estar declarado en la configuración y normalmente estará disponible después de aplicar.

En los laboratorios el output de EC2 se llama ec2_public_ip; linux_public_ip solo funcionará si ese output existe en el módulo que ejecutas.

**Salida inventada:**

```text
ec2_public_ip = "54.123.45.67"
```

## 9. Ver dependencias con Graphviz

```console
terraform graph
```

Imprime las dependencias en formato DOT. Para guardarlas como imagen SVG necesitas tener instalado Graphviz y que dot esté disponible en PATH:

```bash
terraform graph | dot -Tsvg > graph.svg
```

graph.svg es un archivo generado para visualizar el orden de dependencias; puede volver a crearse y no necesita subirse al repositorio.

## 10. Administrar el estado

El state relaciona las direcciones del código con los IDs reales y puede contener datos sensibles. No lo edites manualmente ni lo publiques.

### Listar recursos registrados

```console
terraform state list
```

Lista las direcciones que conoce el state del workspace actual.

**Salida inventada:**

```text
aws_instance.public_instance
aws_security_group.sg_public_instance
aws_subnet.public_subnet
aws_vpc.vpc_virginia
```

### Mostrar atributos de un recurso

```console
terraform state show aws_instance.public_instance
```

Muestra los atributos que Terraform tiene guardados para esa dirección, como el ID y el tipo de instancia.

### Cambiar la dirección de un recurso

```console
terraform state mv aws_subnet.public_subnet aws_subnet.public_subnet_primary
```

Cambia la dirección guardada en el state sin destruir el objeto real. Puede servir para un renombre. Haz un respaldo seguro antes de cambiar el state.

El ejemplo original tenía ws_subnet.public_subnet_primary como destino; le faltaba la a inicial. Usa el tipo completo aws_subnet.

### Descargar una copia del state

```console
terraform state pull > terraform-state-backup.tfstate
```

Lee el state actual y lo redirige a un archivo. La copia contiene información sensible. Guárdala con permisos restringidos y no la subas. No redirijas esta salida a terraform.tfstate, porque podrías truncar o sobrescribir el state local.

### Quitar una dirección del state sin borrar infraestructura

```console
terraform state rm aws_instance.public_instance
```

Quita la asociación del state, pero no destruye la instancia de AWS. Si el bloque resource sigue en el código, un plan posterior puede proponer crear otra instancia. Para dejar de administrar un recurso sin destruirlo, Terraform moderno también ofrece el bloque removed.

## 11. Forzar o cancelar un reemplazo

### Marcar para reemplazo: comando legado

```console
terraform taint aws_instance.public_instance
```

taint marcaba el recurso para que se reemplazara en una operación posterior. Está obsoleto. Para que el reemplazo aparezca en el plan que vas a revisar, usa:

```console
terraform plan -replace=aws_instance.public_instance
terraform apply -replace=aws_instance.public_instance
```

### Quitar la marca: comando legado

```console
terraform untaint aws_instance.public_instance
```

untaint quita la marca de reemplazo puesta previamente con taint. Se conserva aquí por ser parte de los apuntes; en flujos nuevos, prefiere planificar con -replace.

## 12. Importar infraestructura existente

```console
terraform import aws_instance.mywebserver i-0123456789abcdef0
```

Importa un objeto existente al state y lo asocia a la dirección indicada. Para EC2, el ID suele tener el formato i- seguido de caracteres. El formato depende del recurso y lo define el provider.

Antes de importar, declara el bloque resource de destino. El comando CLI cambia el state; no escribe automáticamente todo el código HCL. Después ejecuta terraform plan y ajusta la configuración para que describa el recurso real. En Terraform moderno también se puede declarar la importación en un bloque import de HCL.

## 13. Usar workspaces

Los workspaces CLI permiten guardar estados separados para un mismo directorio de configuración. Comparten backend, código y credenciales; no son una barrera de seguridad entre ambientes.

### Listar workspaces

```console
terraform workspace list
```

El asterisco identifica el workspace seleccionado.

### Crear un workspace

```console
terraform workspace new dev
```

Crea y selecciona el workspace llamado dev.

### Seleccionar el workspace predeterminado

```console
terraform workspace select default
```

Cambia al workspace default. Comprueba el workspace activo antes de planificar o aplicar.

### Mostrar el workspace actual

```console
terraform workspace show
```

Imprime el nombre del workspace seleccionado.

### Eliminar un workspace

```console
terraform workspace delete dev
```

Elimina el workspace dev, no los archivos .tf. No puedes eliminar el workspace actualmente seleccionado. Comprueba qué recursos administra ese estado antes de borrarlo.

## 14. Probar expresiones en la consola

```console
terraform console
```

Abre una consola interactiva para probar funciones y expresiones de Terraform. Por ejemplo:

```hcl
length(["ssh", "http", "https"])
```

Salida inventada:

```text
3
```

Escribe exit o presiona Ctrl+C para salir.

## 15. Depurar con logs

TF_LOG activa los registros de depuración. Los niveles anotados en el curso son TRACE, DEBUG e INFO; también existen WARN y ERROR.

```bash
export TF_LOG="TRACE"
export TF_LOG="DEBUG"
export TF_LOG="INFO"
```

TF_LOG_PATH indica dónde guardar los logs cuando TF_LOG está activado:

```bash
export TF_LOG_PATH="logs.txt"
```

Al terminar, desactiva las variables de la sesión:

```bash
unset TF_LOG
unset TF_LOG_PATH
```

TRACE genera mucho detalle. Los registros pueden incluir información sensible; no los compartas sin revisarlos. El .gitignore del proyecto excluye archivos .log.

## 16. Herramientas complementarias

Las notas llaman “plugins” a varias herramientas con funciones distintas: costos, seguridad, lint y versiones.

### Infracost: estimar costos

Comando anotado en el curso:

```console
infracost breakdown --path .
```

Esta sintaxis corresponde a versiones anteriores del CLI. La documentación actual presenta el escaneo del proyecto así:

```console
infracost scan .
```

Estima costos según recursos, región y supuestos de uso; no es una factura final. La salida puede mostrar estimaciones por recurso y políticas FinOps. Configura autenticación de forma segura y no subas el token.

### tfsec y Trivy: analizar seguridad

Comando anotado originalmente:

```console
tfsec
```

El proyecto tfsec informa que sus capacidades de escaneo IaC forman parte de Trivy. Para un flujo nuevo se puede escanear el directorio así:

```console
trivy config .
```

El escáner identifica posibles riesgos. Lee cada hallazgo en contexto; la herramienta no reemplaza la revisión de la arquitectura.

### TFLint: revisar el código

```console
tflint --init
tflint
```

--init instala plugins que se hayan declarado en .tflint.hcl. Después tflint analiza la configuración. Para recorrer los subdirectorios del proyecto:

```console
tflint --recursive
```

Las reglas específicas de AWS requieren configurar el ruleset de AWS. TFLint complementa fmt, validate y plan.

### tfenv: gestionar versiones de Terraform

```bash
tfenv list-remote
tfenv install 1.17.3
tfenv use 1.17.3
tfenv list
```

list-remote muestra versiones disponibles; install descarga una versión; use selecciona la activa; list muestra las instaladas. La configuración del proyecto declara el rango compatible en required_version. En Windows, tfenv se usa normalmente desde Git Bash o WSL.

## 17. Usar el módulo externo del curso

La URL indicada en las notas es [eanselmi/ec2-rds-scheduler/aws](https://registry.terraform.io/modules/eanselmi/ec2-rds-scheduler/aws/latest). Es un módulo de Terraform Registry, no un plugin.

La ficha describe automatización de horarios para recursos AWS. Antes de usarlo, revisa la versión, entradas, providers, permisos IAM y costos. Ejemplo de llamada desde HCL:

```hcl
module "ec2_rds_scheduler" {
  source  = "eanselmi/ec2-rds-scheduler/aws"
  version = "1.1.0"
}
```

Después de agregar un módulo remoto, inicializa y revisa el plan:

```console
terraform init
terraform plan
```

Completa las variables requeridas de acuerdo con la versión que decidas usar.

## 18. Conectarse por SSH

```bash
ssh -i mykey.pem ec2-user@44.223.25.103
```

Conecta a una instancia Linux con la llave privada mykey.pem. Necesitas que la llave exista localmente, que el usuario corresponda a la AMI, que la IP sea alcanzable y que el Security Group permita el puerto 22 desde tu red. La IP es ficticia. No subas ni compartas la llave; restringe SSH a tu dirección de origen.

## Referencias

- [Comandos Terraform CLI](https://developer.hashicorp.com/terraform/cli/commands)
- [init](https://developer.hashicorp.com/terraform/cli/commands/init), [plan](https://developer.hashicorp.com/terraform/cli/commands/plan), [apply](https://developer.hashicorp.com/terraform/cli/commands/apply)
- [Comandos de state](https://developer.hashicorp.com/terraform/cli/commands/state) y [workspaces](https://developer.hashicorp.com/terraform/cli/workspaces)
- [Infracost CLI](https://www.infracost.io/docs/features/cli_commands/)
- [tfsec y migración a Trivy](https://github.com/aquasecurity/tfsec)
- [TFLint](https://github.com/terraform-linters/tflint)
- [tfenv](https://github.com/tfutils/tfenv)
- [Módulo eanselmi/ec2-rds-scheduler/aws](https://registry.terraform.io/modules/eanselmi/ec2-rds-scheduler/aws/latest)

