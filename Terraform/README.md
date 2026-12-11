# Guía práctica de Terraform

> Apuntes de referencia en español a partir de `info.md` y los laboratorios `Lab_1`, `Lab_2` y `Lab_3`. Las salidas de consola de esta guía son inventadas e ilustrativas; no se ejecutaron planes ni se crearon recursos en AWS.

## Tabla de contenido

- [1. Conceptos y estructura](#1-conceptos-y-estructura)
- [2. Análisis de los laboratorios](#2-análisis-de-los-laboratorios)
- [3. Flujo de trabajo y comandos](#3-flujo-de-trabajo-y-comandos)
- [4. Variables y tipos](#4-variables-y-tipos)
- [5. Recursos, data sources y dependencias](#5-recursos-data-sources-y-dependencias)
- [6. Providers y versiones](#6-providers-y-versiones)
- [7. Locals y expresiones](#7-locals-y-expresiones)
- [8. Outputs](#8-outputs)
- [9. Count, for_each y condiciones](#9-count-for_each-y-condiciones)
- [10. Bloques dinámicos](#10-bloques-dinámicos)
- [11. Lifecycle y reemplazos](#11-lifecycle-y-reemplazos)
- [12. Provisioners y scripts](#12-provisioners-y-scripts)
- [13. Estado e importación](#13-estado-e-importación)
- [14. Workspaces y backends](#14-workspaces-y-backends)
- [15. Logs y variables de entorno](#15-logs-y-variables-de-entorno)
- [16. Módulos](#16-módulos)
- [17. Buenas prácticas y errores corregidos](#17-buenas-prácticas-y-errores-corregidos)
- [18. Plugins y herramientas](#18-plugins-y-herramientas)
- [19. Referencias](#19-referencias)

## 1. Conceptos y estructura

Terraform es una herramienta de infraestructura como código. Se declara el estado deseado en HCL y Terraform compara la configuración con su estado y con los objetos reales del proveedor. Primero genera un plan; luego, si se aprueba, aplica las acciones.

Los archivos `.tf` de un mismo directorio raíz forman un módulo. No importa si se llaman `main.tf`, `vpc.tf` o `outputs.tf`: Terraform carga todos los archivos de configuración de ese directorio. Un subdirectorio, como `Lab_3/modulos/s3`, es otro módulo que se llama mediante un bloque `module`.

| Concepto | Para qué sirve | Ejemplos del repositorio |
|---|---|---|
| Provider | Plugin que conecta Terraform con una API | `aws`, `local`, `random` |
| Resource | Declara un objeto que Terraform crea y administra | `aws_vpc`, `aws_instance`, `local_file` |
| Data source | Consulta un objeto existente | `data.aws_key_pair.key` |
| Variable | Entrada configurable del módulo | `var.virginia_cidr` |
| Local | Valor calculado y reutilizado en el módulo | `local.sufix` |
| Output | Valor que el módulo expone | `ec2_public_ip`, `s3_arn` |
| State | Relación entre direcciones Terraform e IDs reales | `terraform.tfstate` |
| Module | Conjunto reutilizable de configuración | `Lab_3/modulos/s3` |

Flujo básico:

```mermaid
flowchart LR
  A[Escribir HCL] --> B[terraform init]
  B --> C[terraform fmt y validate]
  C --> D[terraform plan]
  D -->|Revisar| E[terraform apply]
  E --> F[Estado y outputs]
```

**Directorio de trabajo:** ejecuta los comandos dentro de cada laboratorio, porque cada directorio tiene su propio módulo y estado. Desde esta raíz puedes usar `terraform -chdir=Lab_1 plan`, `terraform -chdir=Lab_2 plan`, etc.

## 2. Análisis de los laboratorios

### Lab_1: recursos locales

- `random.tf` declara cinco recursos `random_string.sufijo`; cada uno genera un sufijo de cuatro letras minúsculas.
- `local.tf` usa `count = 5` y `count.index` para crear cinco archivos `productos-<sufijo>.txt` mediante el provider `local`.
- No crea recursos en AWS. Los suffixes aleatorios cortos pueden colisionar; no los uses como garantía de unicidad para nombres globales.
- El directorio contiene estado local, caché de providers y un lock file. La caché y el estado son locales; el lock file sí se debe versionar.

### Lab_2: AWS sin módulo propio

- `providers.tf` requiere AWS y Random. El provider AWS predeterminado usa `us-east-1` y declara un alias `ohio` en `us-east-2`.
- `vpc.tf` declara VPC, subred pública y privada, Internet Gateway, tabla de rutas pública, asociación y Security Group. El bloque `dynamic "ingress"` genera una regla por puerto.
- `data.tf` busca un key pair EC2 existente llamado `mykey` en la cuenta y región elegidas.
- `ec2.tf` tiene una EC2 individual y, además, ejemplos activos de EC2 con `count`, `for_each` y condición. Una aplicación completa podría crear varias EC2 redundantes y producir cargos.
- `s3.tf` crea un bucket; `locals.tf` calcula nombres con etiquetas y un sufijo aleatorio.
- `output.tf` expone la IP pública de la instancia individual.
- `scripts/userdata.sh` escribe un archivo e instala e inicia Apache con `yum`. El script supone una AMI Linux compatible con `yum`.

### Lab_3: AWS con módulo local

Conserva ejemplos similares a Lab_2 y llama al módulo local `modulos/s3` desde `vpc.tf`. El módulo hijo recibe `bucket_name`, crea un bucket y expone su ARN. El módulo raíz entrega ese ARN con el output `s3_arn`. Los recursos con `count` y `for_each` también están declarados de forma activa.

### Observaciones importantes del código

1. Los Security Groups reciben `sg_ingress_cidr = "0.0.0.0/0"`. Eso abre los puertos declarados a cualquier IPv4. Limita SSH (22) a tu IP o a una red confiable y aplica el mínimo acceso por puerto.
2. Hay una ruta pública hacia Internet. La subred llamada `private_subnet` no tiene tabla de rutas propia ni NAT Gateway en estos ejemplos; su nombre no basta para garantizar aislamiento o salida privada.
3. `depends_on` entre las dos subredes parece innecesario: ambas usan el ID de la VPC y las referencias crean dependencias implícitas.
4. El alias AWS `ohio` no está usado por recursos activos ni tiene `default_tags`. Un recurso debe indicar `provider = aws.ohio`; un módulo debe recibir el alias en su argumento `providers`.
5. `tags` se configura en `default_tags` solo del provider predeterminado. No asumas que otro alias hereda esas etiquetas.
6. Las variables `ec2_specs` y `tags` están declaradas como mapas de strings; un `object` con atributos explícitos ofrece validación y documentación más claras para una estructura fija.
7. `sufix` tiene un error ortográfico; conviene escribir `suffix`. Los nombres con guion pueden confundirse con la resta en expresiones. Para `s3-sufix`, prefiere `s3_suffix` y valida con Terraform.
8. El nombre de bucket del módulo está codificado en la llamada. Los nombres S3 deben ser globalmente únicos; en un proyecto real, recibe el nombre como variable y valida sus condiciones.
9. El directorio de cada laboratorio contiene `terraform.tfstate`, `terraform.tfvars` y archivos `mykey.pem`. Estado y llaves privadas son datos sensibles: no deben subirse.
10. El archivo `.terraform.lock.hcl` sí se recomienda versionar. No subas `.terraform/`, que contiene providers y módulos descargados.

## 3. Flujo de trabajo y comandos

### Referencia rápida

| Comando | Acción | Opciones comunes |
|---|---|---|
| `terraform init` | Inicializa módulo, backend, providers y módulos | `-upgrade`, `-reconfigure`, `-backend=false` |
| `terraform plan` | Muestra cambios propuestos sin aplicarlos | `-out`, `-var`, `-var-file`, `-target`, `-replace`, `-destroy` |
| `terraform apply` | Ejecuta un plan aprobado | `-auto-approve`, `-var`, `-var-file`, `-replace` |
| `terraform destroy` | Destruye recursos del estado seleccionado | `-target`, `-var-file` |
| `terraform fmt` | Formatea código HCL | `-recursive`, `-check`, `-diff` |
| `terraform validate` | Comprueba la configuración del módulo | `-no-color`, `-json` |
| `terraform show` | Muestra el estado o un plan guardado | `-no-color`, `-json` |
| `terraform providers` | Lista providers requeridos por la configuración | `-no-color` |
| `terraform output` | Consulta los outputs guardados | `-json`, `-raw` |
| `terraform graph` | Genera un grafo DOT de dependencias | Se puede canalizar a Graphviz |
| `terraform console` | Evalúa expresiones de Terraform | `-plan` |
| `terraform state` | Inspecciona o cambia asociaciones del estado | `list`, `show`, `mv`, `rm`, `pull` |
| `terraform import` | Importa un objeto existente al estado | `-config`, `-var-file` |
| `terraform workspace` | Gestiona estados separados del mismo directorio | `list`, `new`, `select`, `show`, `delete` |

Consulta la ayuda que corresponde a la versión instalada:

```console
terraform -help
terraform plan -help
terraform state -help
```

### `terraform init`

Inicializa un directorio nuevo y se repite tras cambiar providers, módulos o backend. Es seguro repetirlo. `-upgrade` busca versiones nuevas que satisfagan las restricciones y puede actualizar `.terraform.lock.hcl`; úsalo de forma intencional.

```console
terraform -chdir=Lab_2 init
terraform -chdir=Lab_2 init -upgrade
```

Salida inventada:

```text
Initializing provider plugins...
- Installing hashicorp/aws v6.71.0...
Terraform has been successfully initialized!
```

### `terraform plan`

Lee el estado actual y compara la configuración para presentar acciones. Por sí solo no cambia infraestructura. Sin `-out` el plan es especulativo. Con `-out` se guarda un plan ejecutable; ese archivo puede contener datos sensibles.

```console
terraform -chdir=Lab_2 plan
terraform -chdir=Lab_2 plan -out=aws.plan

# Sobrescribir una variable en esta ejecución
terraform -chdir=Lab_2 plan -var='virginia_cidr=10.20.0.0/16'

# Usar valores de otro archivo
terraform -chdir=Lab_2 plan -var-file=dev.tfvars
```

`-var` usa `nombre=valor`; `-var-file` carga varias asignaciones. No pegues secretos como argumentos: pueden aparecer en el historial o en registros de shell.

Resultado inventado:

```text
Plan: 5 to add, 0 to change, 0 to destroy.
```

### `terraform apply`

Sin plan guardado, vuelve a generar el plan y pide confirmación. Con un archivo de plan, ejecuta las decisiones ya guardadas y no pide confirmación interactiva.

```console
# Flujo interactivo recomendado
terraform -chdir=Lab_2 apply

# Revisar y ejecutar un plan guardado
terraform -chdir=Lab_2 show aws.plan
terraform -chdir=Lab_2 apply aws.plan

# No interactivo; reservar para automatizaciones con controles
terraform -chdir=Lab_2 apply -auto-approve
```

En `info.md` figura `--auto-aprove=true`, que tiene errores de escritura. La forma correcta es `-auto-approve`. Evita omitir la revisión del plan en entornos reales.

Salida inventada:

```text
Apply complete! Resources: 5 added, 0 changed, 0 destroyed.
```

### `terraform destroy`

Destruye todos los objetos que el estado actual administra; no elimina la configuración HCL. Antes, revisa lo que destruirá:

```console
terraform -chdir=Lab_2 plan -destroy
terraform -chdir=Lab_2 destroy
```

Salida inventada:

```text
Plan: 0 to add, 0 to change, 5 to destroy.
```

### Apuntar a un recurso: `-target`

Limita el plan a la dirección indicada y las dependencias necesarias. Úsalo para recuperación o casos puntuales; puede dejar cambios pendientes fuera del objetivo. No es una forma habitual de ordenar recursos.

```console
terraform -chdir=Lab_2 plan -target=aws_subnet.public_subnet
terraform -chdir=Lab_2 apply -target=aws_subnet.public_subnet
```

### Forzar reemplazo: `-replace`

Hace que una instancia se reemplace aunque Terraform no detecte un cambio que lo exija. El plan muestra el efecto antes de aplicar:

```console
terraform -chdir=Lab_2 plan -replace=aws_instance.public_instance
terraform -chdir=Lab_2 apply -replace=aws_instance.public_instance
```

### `fmt`, `validate`, `show` y `providers`

```console
terraform -chdir=Lab_2 fmt -recursive
terraform -chdir=Lab_2 fmt -check -recursive
terraform -chdir=Lab_2 validate
terraform -chdir=Lab_2 show
terraform -chdir=Lab_2 show aws.plan
terraform -chdir=Lab_2 show -json aws.plan
terraform -chdir=Lab_2 providers
```

- `fmt -check` informa qué archivos no tienen formato estándar sin modificarlos.
- `validate` valida el módulo actual; no recibe un archivo individual. `terraform validate local.tf` no es válido. En cambio, `terraform fmt local.tf` sí formatea un archivo concreto.
- `show` recibe un archivo de plan o muestra estado. `terraform show DIRECCION` no selecciona un recurso.
- `show -json` es útil para herramientas, pero el JSON puede exponer valores sensibles.

Salidas inventadas:

```text
# fmt -check encontró cambios
Lab_2/vpc.tf

# validate exitoso
Success! The configuration is valid.
```

### `output` y grafo

```console
terraform -chdir=Lab_2 output
terraform -chdir=Lab_2 output ec2_public_ip
terraform -chdir=Lab_2 output -raw ec2_public_ip
terraform -chdir=Lab_2 output -json

# Si Graphviz (dot) está instalado
terraform -chdir=Lab_2 graph | dot -Tsvg -o Lab_2/graph.svg
```

`output` consulta datos del módulo raíz guardados tras aplicar. El grafo sale en formato DOT; Graphviz puede convertirlo a SVG.

Salida inventada:

```text
ec2_public_ip = "54.123.45.67"
```

### SSH del apunte

```bash
ssh -i mykey.pem ec2-user@44.223.25.103
```

Se ejecuta desde el directorio donde está la llave y requiere IP real, usuario compatible con la AMI y reglas de red. La IP es ficticia. Nunca compartas la clave privada y limita SSH por origen.

### Otras salidas de comandos (inventadas)

Los mensajes exactos dependen de la versión y del provider. Estos ejemplos solo sirven para reconocer el tipo de resultado:

```text
# terraform providers
Providers required by configuration:
.
├── provider[registry.terraform.io/hashicorp/aws]
└── provider[registry.terraform.io/hashicorp/random]

# terraform state show aws_instance.public_instance
# aws_instance.public_instance:
resource "aws_instance" "public_instance" {
    id            = "i-0123456789abcdef0"
    public_ip     = "54.123.45.67"
    instance_type = "t3.micro"
}

# terraform state mv ...
Move "aws_subnet.public_subnet" to "aws_subnet.public_subnet_primary"
Successfully moved 1 object(s).

# terraform state rm aws_instance.public_instance
Removed aws_instance.public_instance
Successfully removed 1 resource instance(s).
```

`terraform state pull` imprime JSON del estado (por ejemplo, versión, serial y recursos). No publiques esa respuesta ni la redirijas a un archivo sin protegerlo. `terraform import` informa la lectura y asociación del ID y termina con `Import successful!`; después revisa el plan.

## 4. Variables y tipos

Una variable define la entrada de un módulo y se consulta como `var.nombre`.

### Argumentos habituales

| Argumento | Para qué sirve |
|---|---|
| `type` | Tipo esperado |
| `default` | Valor usado si el llamador no entrega uno |
| `description` | Documenta propósito y formato |
| `validation` | Rechaza valores que incumplen una regla |
| `sensitive` | Redacta apariciones normales en CLI; no cifra ni quita el valor del state |
| `nullable` | Permite o impide `null` |

```hcl
variable "virginia_cidr" {
  description = "CIDR de la VPC"
  type        = string

  validation {
    condition     = can(cidrnetmask(var.virginia_cidr))
    error_message = "Ingresa un CIDR IPv4 válido, como 10.10.0.0/16."
  }
}
```

En los laboratorios `virginia_cidr` no declara tipo ni validación. Aunque hay argumentos opcionales, conviene explicitar la interfaz.

### Tipos de Terraform

| Tipo | Ejemplo | Característica |
|---|---|---|
| `string` | `"us-east-1"` | Texto |
| `number` | `3` o `0.5` | Número entero o decimal |
| `bool` | `true` / `false` | Valor lógico |
| `list(T)` | `["a", "b"]` | Colección ordenada, índices desde cero |
| `set(T)` | `toset(["a", "b"])` | Valores únicos sin orden |
| `map(T)` | `{ dev = "10.0.0.0/16" }` | Claves a valores del mismo tipo |
| `object({...})` | `{ ami = string }` | Atributos nombrados y tipados |
| `tuple([...])` | `["dev", 3, true]` | Posiciones ordenadas con tipo por posición |
| `any` | cualquier estructura | Úsalo solo si el módulo acepta realmente cualquier tipo |
| `null` | `null` | Ausencia de valor; en ciertos argumentos equivale a omitirlo |

En el código aparecen `list(string)`, `list(number)` y `map(string)`. En declaraciones comentadas aparecen `set`, `object` y `tuple`. Las listas empiezan en cero; un set no tiene orden estable, así que no uses sus índices para identidad.

```hcl
variable "subnet_cidrs" {
  description = "Primero subnet pública, luego privada"
  type        = list(string)
}

variable "ec2_specs" {
  description = "Especificación de la instancia"
  type = object({
    ami          = string
    instance_type = string
  })
}
```

```hcl
subnet_cidrs = ["10.10.0.0/24", "10.10.1.0/24"]

ec2_specs = {
  ami           = "ami-0123456789abcdef0"
  instance_type = "t3.micro"
}
```

Accesos: `var.subnet_cidrs[0]`, `var.ec2_specs.ami`, `var.tags["owner"]`.

### Asignar valores

| Fuente | Ejemplo |
|---|---|
| Archivo automático | `terraform.tfvars`, `terraform.tfvars.json`, `*.auto.tfvars` |
| Archivo indicado | `terraform plan -var-file=dev.tfvars` |
| CLI | `terraform plan -var='environment=dev'` |
| Entorno | `TF_VAR_environment=dev` |
| Workspace de HCP Terraform | Variables gestionadas fuera del repositorio |

No versionas variables específicas o secretas; la excepción segura suele ser un archivo de plantilla tipo `dev.example.tfvars`. El `.gitignore` de este proyecto ignora `*.tfvars` y permite esos ejemplos por extensión. Utiliza un gestor de secretos o credenciales temporales para secretos; la opción `sensitive` no protege el archivo de estado.

## 5. Recursos, data sources y dependencias

### Resource: administrar

`resource` declara un objeto que Terraform crea y administra.

```hcl
resource "aws_vpc" "vpc_virginia" {
  cidr_block = var.virginia_cidr

  tags = {
    Name = "vpc-virginia"
  }
}
```

Su dirección es `aws_vpc.vpc_virginia`. El tipo lo define el provider; el nombre local sirve para referencias.

### Data source: consultar

`data` lee información de un objeto existente; no lo crea ni se hace dueño de su ciclo de vida.

```hcl
data "aws_key_pair" "key" {
  key_name = "mykey"
}

resource "aws_instance" "public_instance" {
  key_name = data.aws_key_pair.key.key_name
}
```

Se consulta como `data.TIPO.NOMBRE.atributo`. El key pair debe existir en la región y cuenta seleccionadas.

### Dependencias

Referenciar un atributo crea una dependencia implícita. Por ejemplo, `vpc_id = aws_vpc.vpc_virginia.id` hace que la subred espere a la VPC. Usa `depends_on` solo para expresar una dependencia real que no se ve en las referencias; dependencias innecesarias reducen el paralelismo.

## 6. Providers y versiones

Un provider es un plugin que habla con una plataforma. `required_providers` define origen y versiones; `provider` configura región, credenciales y otros parámetros.

```hcl
terraform {
  required_version = "~> 1.17.3"

  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = ">= 6.69.0, <= 6.71.0, != 6.70.0"
    }
    random = {
      source  = "hashicorp/random"
      version = "3.4.3"
    }
  }
}

provider "aws" {
  region = "us-east-1"
  default_tags {
    tags = var.tags
  }
}

provider "aws" {
  alias  = "ohio"
  region = "us-east-2"
}
```

- `required_version` restringe la CLI; `version` restringe cada provider.
- `~> 1.17.3` permite versiones desde `1.17.3` hasta antes de `1.18.0`.
- `.terraform.lock.hcl` fija las versiones elegidas y sus hashes. Se recomienda versionarlo.
- No pongas credenciales AWS en HCL. Usa perfiles de AWS CLI, variables de entorno protegidas o roles temporales.
- Sin alias se usa el provider predeterminado. Un recurso en Ohio debe declarar `provider = aws.ohio`.
- Pasa un alias a un módulo mediante `providers = { aws = aws.ohio }`.
- `terraform providers` lista requerimientos de providers de configuración y módulos.

## 7. Locals y expresiones

`locals` define valores internos calculados que se reutilizan. No son entradas del llamador.

```hcl
locals {
  suffix        = "${var.tags.project}-${var.tags.env}-${var.tags.region}"
  bucket_suffix = "${var.tags.project}-${random_string.s3_suffix.id}"
}

resource "aws_vpc" "example" {
  cidr_block = var.virginia_cidr
  tags = {
    Name = "vpc-${local.suffix}"
  }
}
```

`var.sufix` sería una variable; `local.suffix` es un valor local. Se puede usar `${...}` dentro de cadenas o asignar la expresión directamente, como `name = local.suffix`. En los laboratorios, normaliza `sufix` a `suffix` y `s3-sufix` a `s3_suffix` para facilitar lectura y evitar ambigüedades.

### Operadores y funciones útiles

| Expresión | Resultado |
|---|---|
| `a == b`, `a != b` | Comparar valores |
| `a && b`, `a || b`, `!a` | Y, O y negación |
| `condicion ? x : y` | Elegir valor |
| `length(lista)` | Número de elementos |
| `toset(lista)` | Convierte una lista a set para `for_each` |
| `lookup(mapa, clave, alternativo)` | Busca una clave o devuelve un alternativo |
| `merge(mapa_a, mapa_b)` | Une mapas; las claves posteriores prevalecen |
| `file("ruta")` | Lee un archivo existente durante la evaluación |
| `format("web-%02d", count.index + 1)` | Formatea una cadena |
| `can(expr)` / `try(expr, alternativo)` | Comprueba o maneja una evaluación que puede fallar |

Usa `path.module` para construir una ruta relativa al módulo, por ejemplo `file("${path.module}/scripts/userdata.sh")`. Así no dependes del directorio desde donde se lanzó Terraform.

Las expresiones `for` transforman colecciones:

```hcl
locals {
  nombres_mayusculas = [for nombre in var.instancias : upper(nombre)]
  mapa_puertos       = { for puerto in var.ingress_port_list : tostring(puerto) => puerto }
}
```

## 8. Outputs

Un `output` devuelve un valor del módulo raíz a la terminal o un valor del hijo al módulo padre.

```hcl
output "ec2_public_ip" {
  description = "IP pública de la instancia"
  value       = aws_instance.public_instance.public_ip
}

# Este output vive dentro del módulo hijo
output "s3_bucket_arn" {
  value = aws_s3_bucket.cerberus_bucket.arn
}
```

El root module puede reexponer el output de un módulo:

```hcl
output "s3_arn" {
  description = "ARN expuesto por el módulo raíz"
  value       = module.mybucket.s3_bucket_arn
}
```

| Argumento | Uso |
|---|---|
| `value` | Valor que devuelve (requerido) |
| `description` | Documenta su significado |
| `sensitive` | Oculta el valor en presentación normal, no lo quita del estado |
| `precondition` | Valida una condición antes de exponerlo |
| `depends_on` | Dependencia explícita solo cuando haga falta |

Consulta con `terraform output`, `terraform output ec2_public_ip`, `terraform output -raw ec2_public_ip` o `terraform output -json`. Las opciones `-raw` y `-json` pueden mostrar valores sensibles como texto claro. Outputs y estado deben protegerse.

## 9. Count, for_each y condiciones

### `count`: instancias con índice

Úsalo para varias instancias parecidas identificadas por su posición.

```hcl
variable "instancias" {
  type    = list(string)
  default = ["apache", "mysql", "jumpserver"]
}

resource "aws_instance" "public_instance_count" {
  count         = length(var.instancias)
  ami           = var.ec2_specs.ami
  instance_type = var.ec2_specs.instance_type
  subnet_id     = aws_subnet.public_subnet.id

  tags = {
    Name = var.instancias[count.index]
  }
}
```

`count.index` empieza en cero. Direcciones: `aws_instance.public_instance_count[0]`, `[1]` y `[2]`. Reordenar o quitar elementos puede cambiar la asociación entre índice y objeto y provocar reemplazos.

### `for_each`: instancias con clave

Úsalo cuando las instancias se identifican por un nombre estable. Acepta un map o set conocido antes de crear los recursos.

```hcl
resource "aws_instance" "public_instance_for" {
  for_each      = toset(var.instancias)
  ami           = var.ec2_specs.ami
  instance_type = var.ec2_specs.instance_type
  subnet_id     = aws_subnet.public_subnet.id

  tags = {
    Name = each.value
  }
}
```

En un set, `each.key` y `each.value` tienen el mismo valor. Direcciones: `aws_instance.public_instance_for["apache"]`. No se permite usar `count` y `for_each` simultáneamente en el mismo bloque.

| Necesidad | Patrón |
|---|---|
| Cantidad o elementos casi idénticos en lista | `count` |
| Elementos nombrados o con configuración diferente | `for_each` |
| Recurso opcional encendido/apagado | `count = condicion ? 1 : 0` |

Al pasar un recurso existente de `count` a `for_each`, considera una migración con `moved` para que Terraform no interprete que cambió la identidad de los objetos.

### Condición ternaria

Sintaxis: `condicion ? valor_si : valor_no`. Ambos valores deben tener tipos compatibles.

```hcl
variable "enable_monitoring" {
  type    = bool
  default = false
}

resource "aws_instance" "monitor" {
  count         = var.enable_monitoring ? 1 : 0
  ami           = var.ec2_specs.ami
  instance_type = var.ec2_specs.instance_type
  subnet_id     = aws_subnet.public_subnet.id
}
```

Con `false` crea cero instancias; con `true`, una, a la que se accede como `aws_instance.monitor[0]`. En el laboratorio el booleano se usa correctamente; no lo compares con el número `1`.

## 10. Bloques dinámicos

`dynamic` genera bloques anidados repetidos dentro de un recurso, data source o provider; no crea recursos independientes. En `Lab_2` y `Lab_3` genera una regla por puerto:

```hcl
variable "ingress_port_list" {
  type    = list(number)
  default = [22, 80, 443]
}

dynamic "ingress" {
  for_each = var.ingress_port_list
  content {
    from_port   = ingress.value
    to_port     = ingress.value
    protocol    = "tcp"
    cidr_blocks = [var.sg_ingress_cidr]
  }
}
```

`for_each` define cuántos bloques se generan. El iterador implícito toma el nombre de la etiqueta (`ingress`) y expone `key` y `value`. Puedes cambiarlo con `iterator = puerto`. No se pueden generar metaargumentos como `lifecycle` y `provisioner`. Prefiere bloques literales si hay pocos casos y no necesitas una abstracción dinámica.

## 11. Lifecycle y reemplazos

El metaargumento `lifecycle` ajusta el ciclo de vida de un recurso:

```hcl
resource "aws_instance" "example" {
  # argumentos del recurso

  lifecycle {
    create_before_destroy = true
    prevent_destroy       = true
    ignore_changes        = [tags]
    replace_triggered_by  = [aws_subnet.private_subnet.id]
  }
}
```

| Regla | Efecto | Precaución |
|---|---|---|
| `create_before_destroy` | Intenta crear el reemplazo antes de destruir el anterior | Puede fallar si el nombre debe ser único o falta cuota |
| `prevent_destroy` | Falla el plan si va a destruir mientras la regla está en la configuración | Quitar el bloque quita la protección; no sustituye un backup |
| `ignore_changes` | Ignora cambios posteriores en atributos indicados | Puede ocultar drift y mantener una configuración inesperada |
| `replace_triggered_by` | Reemplaza si cambia una instancia referenciada | Puede causar reemplazos disruptivos |
| `precondition` / `postcondition` | Comprueba supuestos antes/después de operaciones | Da mensajes de error claros |

Las reglas afectan cómo Terraform arma su grafo. Algunas se procesan muy temprano, así que deben ser valores literales. Los ejemplos de `lifecycle` del laboratorio están comentados.

## 12. Provisioners y scripts

### `local-exec`

Ejecuta un comando en la máquina donde corre Terraform. Los ejemplos escriben la IP cuando EC2 se crea y un mensaje al destruirla. Dentro del provisioner, `self` apunta al recurso actual.

```hcl
resource "aws_instance" "public_instance" {
  # ...

  provisioner "local-exec" {
    command = "echo ${self.public_ip} >> datos_instancia.txt"
  }

  provisioner "local-exec" {
    when    = destroy
    command = "echo instancia ${self.id} destruida >> datos_instancia.txt"
  }
}
```

No referencies `aws_instance.public_instance.public_ip` desde su propio bloque: puede crear un ciclo de dependencia; usa `self`. Los provisioners son la última opción porque fallos parciales no siempre se pueden deshacer. Terraform recomienda agotar alternativas antes de usarlos.

### `remote-exec` y `connection`

`remote-exec` ejecuta comandos en la máquina remota por SSH o WinRM. El ejemplo comentado usa SSH y escribe `hola mundo` en un archivo. Requiere conectividad, usuario válido, configuración de conexión y llave privada protegida. No subas la llave.

### `user_data`

La EC2 lee `scripts/userdata.sh` con `file(...)` y AWS ejecuta el script al iniciar la máquina. El script del curso actualiza paquetes, instala `httpd` con `yum` y lo inicia. Supone una AMI compatible. Para nuevas implementaciones, prefiere imágenes preparadas, `user_data`/cloud-init o AWS Systems Manager a provisioners para configurar el sistema.

Una ruta más robusta para `user_data` es `file("${path.module}/scripts/userdata.sh")`.

## 13. Estado e importación

### El estado

`terraform.tfstate` relaciona direcciones del código con IDs reales y puede contener valores sensibles. No lo edites manualmente ni lo publiques. Usa comandos de Terraform y guarda las copias con acceso restringido.

| Comando | Acción | Ejemplo |
|---|---|---|
| `terraform state list` | Lista direcciones del estado | `terraform -chdir=Lab_2 state list` |
| `terraform state show DIRECCION` | Muestra atributos de una instancia | `terraform -chdir=Lab_2 state show aws_instance.public_instance` |
| `terraform state mv ORIGEN DESTINO` | Cambia la dirección sin destruir el objeto | `terraform -chdir=Lab_2 state mv aws_subnet.public_subnet aws_subnet.public_subnet_primary` |
| `terraform state pull` | Imprime el state actual | `terraform -chdir=Lab_2 state pull` |
| `terraform state rm DIRECCION` | Olvida la asociación del state sin borrar el objeto real | `terraform -chdir=Lab_2 state rm aws_instance.public_instance` |

Ejemplo inventado de `state list`:

```text
aws_instance.public_instance
aws_security_group.sg_public_instance
aws_subnet.public_subnet
aws_vpc.vpc_virginia
```

`terraform state show` recibe una dirección conocida, no solo un nombre de archivo. `terraform state pull > copia.tfstate` puede respaldar una lectura, pero crea otro archivo con información sensible. No lo subas.

`state rm` no destruye el objeto. Si el bloque resource sigue en el código, el siguiente plan puede proponer crear otro. Para dejar de administrar un recurso sin destruirlo, en Terraform 1.7+ considera un bloque `removed` con `lifecycle { destroy = false }`. Para renombrar o mover recursos, revisa `moved`.

### `state mv` y bloques `moved`

El apunte contiene `ws_subnet.public_subnet` como ejemplo de destino; le falta la `a` inicial. Ejemplo corregido:

```console
terraform -chdir=Lab_2 state mv aws_subnet.public_subnet aws_subnet.public_subnet_primary
```

En módulos mantenidos y cambios revisables, un bloque `moved` documenta la migración:

```hcl
moved {
  from = aws_subnet.public_subnet
  to   = aws_subnet.public_subnet_primary
}
```

### Importar infraestructura existente

Importar vincula un objeto que ya existe con una dirección Terraform. No escribe automáticamente toda la configuración HCL. Declara el recurso, importa y luego ajusta el código según el plan.

Método declarativo:

```hcl
resource "aws_instance" "mywebserver" {
  # Completa argumentos que reflejen el objeto real
}

import {
  to = aws_instance.mywebserver
  id = "i-0123456789abcdef0"
}
```

```console
terraform -chdir=Lab_2 plan
terraform -chdir=Lab_2 apply
```

El comando CLI clásico del apunte:

```console
terraform -chdir=Lab_2 import aws_instance.mywebserver i-0123456789abcdef0
```

El ID depende del tipo de recurso y lo documenta el provider. Importa cada objeto a una sola dirección. El comentario de `ec2.tf` recuerda correctamente que debe existir un bloque resource de destino; revisa el plan después.

### `taint` y `untaint`

`terraform taint` marcaba un recurso para reemplazo y `terraform untaint` quitaba la marca. `taint` está obsoleto. Prefiere `terraform plan -replace=DIRECCION`, revisa el resultado y después aplica; así el reemplazo queda visible antes del cambio.

## 14. Workspaces y backends

### Workspaces CLI

Un workspace separa estados para un mismo directorio y una misma configuración.

```console
terraform -chdir=Lab_2 workspace list
terraform -chdir=Lab_2 workspace new dev
terraform -chdir=Lab_2 workspace select dev
terraform -chdir=Lab_2 workspace show
terraform -chdir=Lab_2 workspace delete dev
```

`workspace list` marca el seleccionado con `*`. Usa `terraform workspace select default` para volver al workspace predeterminado. Verifica que el estado ya no administra recursos antes de borrar un workspace. Los workspaces comparten backend, código y credenciales: no son una barrera de seguridad. Para producción o cuentas con controles distintos, considera directorios, backends o cuentas separados.

Salida ilustrativa:

```text
  default
* dev
  stage
```

### Backends y estado remoto

El backend predeterminado es local. En un equipo, un backend remoto permite compartir el estado y algunos admiten bloqueo para evitar escrituras simultáneas. S3 admite estado remoto y bloqueo con `use_lockfile`:

```hcl
terraform {
  backend "s3" {
    bucket       = "mi-bucket-de-estado"
    key          = "proyecto/lab-2.tfstate"
    region       = "us-east-1"
    use_lockfile = true
  }
}
```

Prepara el bucket antes: habilita versionado, cifra datos, restringe IAM y protege recuperación. Después de cambiar backend ejecuta `terraform init` y revisa cuidadosamente cualquier propuesta de migración. Un backend S3 mal configurado no elimina la sensibilidad del state. El bloque backend no puede leer variables ni locals del módulo; pasa datos de backend por mecanismos de configuración compatibles.

## 15. Logs y variables de entorno

### Entradas de variables

Terraform reconoce `TF_VAR_nombre` como valor para `variable "nombre"`. El apunte usa Bash; equivalencias:

```bash
export TF_VAR_virginia_cidr="10.10.0.0/16"
unset TF_VAR_virginia_cidr
```

```powershell
$env:TF_VAR_virginia_cidr = "10.10.0.0/16"
Remove-Item Env:TF_VAR_virginia_cidr
```

### Depuración

Niveles comunes: `TRACE` (muy detallado), `DEBUG`, `INFO`, `WARN`, `ERROR`. `TF_LOG_PATH` indica el archivo para los mensajes si `TF_LOG` está habilitado.

```bash
export TF_LOG="TRACE"
export TF_LOG_PATH="logs.txt"
unset TF_LOG
unset TF_LOG_PATH
```

```powershell
$env:TF_LOG = "DEBUG"
$env:TF_LOG_PATH = "logs.txt"
Remove-Item Env:TF_LOG
Remove-Item Env:TF_LOG_PATH
```

Usa logs detallados para diagnosticar; pueden contener datos que no debes publicar. Este `.gitignore` excluye `*.log`.

### Consola interactiva

`terraform console` evalúa expresiones usando configuración y state. `-plan` permite evaluar el estado que produciría un plan.

```console
terraform -chdir=Lab_2 console
> length(var.ingress_port_list)
3
> exit
```

## 16. Módulos

Un módulo es un directorio de archivos Terraform. El directorio de ejecución es el módulo raíz. Los módulos hijos reciben entradas mediante variables y devuelven datos mediante outputs.

Estructura habitual:

```text
mi-modulo/
├── main.tf
├── variables.tf
├── outputs.tf
└── README.md
```

### El módulo S3 local

`Lab_3/modulos/s3` contiene `variables.tf` (`bucket_name`), `main.tf` (crea `aws_s3_bucket.cerberus_bucket`) y `output.tf` (expone `s3_bucket_arn`).

```hcl
module "mybucket" {
  source      = "./modulos/s3"
  bucket_name = "mi-bucket-globalmente-unico"
}

output "s3_arn" {
  value = module.mybucket.s3_bucket_arn
}
```

El output del hijo se referencia como `module.mybucket.s3_bucket_arn`. Ejecuta `terraform init` después de agregar o cambiar una fuente de módulo.

### Módulo del Registry incluido en `info.md`

La URL mencionada apunta a `eanselmi/ec2-rds-scheduler/aws`. Es un **módulo**, no un plugin de Terraform. La ficha consultada muestra la versión `1.1.0` y describe automatización de horarios de inicio/parada para EC2, ASG, RDS y Aurora mediante Lambda y EventBridge Scheduler. También crea roles IAM y grupos de logs: revisa permisos, código, costos y compatibilidad antes de adoptarlo.

```hcl
module "ec2_rds_scheduler" {
  source  = "eanselmi/ec2-rds-scheduler/aws"
  version = "1.1.0"

  # Añade las entradas requeridas según la versión elegida.
}
```

La ficha indica providers AWS y Archive como requisitos. Fija una versión que hayas revisado, no sigas `latest` sin control.

### Recomendaciones para módulos

- Documenta entradas, defaults y outputs.
- Usa tipos y validaciones explícitas.
- Expón por outputs la información que necesita el padre.
- Fija versiones de módulos publicados y revisa diferencias antes de actualizarlas.
- En S3 decide y documenta acceso público, cifrado, versionado y políticas.

## 17. Buenas prácticas y errores corregidos

### Lista de seguridad

1. No subas estado, planes, tfvars sensibles, credenciales ni llaves privadas.
2. Usa credenciales temporales de AWS y permisos mínimos; evita access keys escritas en HCL.
3. Antes de plan/apply confirma directorio, cuenta, región y workspace.
4. Revisa cambios destructivos, reemplazos, cantidad de EC2, reglas de red y costo.
5. Limita SSH por dirección de origen; no abras todos los puertos a Internet.
6. No uses `-target` para las operaciones normales.
7. No uses `-auto-approve` sin controles de revisión.
8. Versiona `.terraform.lock.hcl`, ignora la caché `.terraform/`.
9. No modifiques state a mano; usa comandos o bloques de migración.
10. Destruye laboratorios al acabar para detener cargos de AWS.

### Correcciones del material fuente

| Material original | Aclaración |
|---|---|
| `terraform apply --auto-aprove=true` | Error tipográfico; es `terraform apply -auto-approve` |
| `terraform validate local.tf` | `validate` comprueba el módulo entero, no un solo archivo |
| `terraform show $recurso` | Para una dirección usa `terraform state show DIRECCION` |
| Destino `ws_subnet...` en `state mv` | Completa la dirección, por ejemplo `aws_subnet.public_subnet_primary` |
| `destroy` “destruye el plan y archivos” | Destruye los recursos administrados; HCL permanece |
| `import` “carga recursos en código” | Vincula un objeto con state; la configuración se escribe por separado |
| `taint` como patrón actual | Obsoleto; usa `-replace` para revisar el plan |
| Guardar state con `terraform state pull > terraform.tfstate` | Puede servir para respaldo, pero la copia también es sensible |
| `0.0.0.0/0` en ingreso | Acepta tráfico de cualquier IP IPv4; limita el origen |

## 18. Plugins y herramientas

El apunte llama “plugins” a herramientas distintas: estimación de costos, análisis de seguridad, lint y selección de versión. No todas son providers o plugins Terraform.

### Infracost: estimación de costos

Estima el costo de recursos descritos por la infraestructura. Depende de precios, región y supuestos de uso; no es una factura ni garantiza el costo real.

El material usa una forma de CLI anterior:

```console
infracost breakdown --path .
```

La documentación actual presenta `infracost scan` para explorar el código:

```console
infracost scan
infracost scan Lab_2
infracost --help
```

Salida ficticia simplificada:

```text
Project: Lab_2
Estimated monthly cost: $18.40
Resources: 1 to add, 0 to change, 0 to destroy
```

La salida puede incluir costos estimados por recurso y políticas FinOps. Configura autenticación de forma segura; no guardes tokens en el repositorio.

### tfsec / Trivy: escaneo de seguridad

`info.md` propone:

```console
tfsec .
```

El proyecto tfsec indica que sus capacidades de infraestructura como código pasaron a Trivy, que analiza Terraform. Para un flujo nuevo:

```console
trivy config .
```

Ejemplo ficticio resumido:

```text
Lab_2/vpc.tf (terraform)
Tests: 4 (PASSED: 3, FAILED: 1)
HIGH: Security group allows ingress from 0.0.0.0/0
```

Revisa contexto y severidad de cada hallazgo; el escáner no sustituye una revisión de diseño. Consulta ayuda y guía de migración para diferencias de opciones.

### TFLint: linter

TFLint busca problemas estáticos y puede agregar reglas específicas de providers mediante plugins. Los comandos del curso:

```console
tflint --init
tflint
```

`--init` instala los plugins declarados en `.tflint.hcl`. Para reglas de AWS configura un ruleset AWS; el conjunto integrado de Terraform no cubre por sí solo todas las reglas del provider.

Ejemplo de configuración (sustituye `x.y.z` por una versión publicada y revisada):

```hcl
plugin "aws" {
  enabled = true
  source  = "github.com/terraform-linters/tflint-ruleset-aws"
  version = "x.y.z"
}
```

```console
tflint --init
tflint
tflint --recursive
```

Resultado ficticio cuando detecta un problema:

```text
2 issue(s) found:
Lab_2/vpc.tf:12:3: Warning - regla de ejemplo
```

Si no hay hallazgos, algunas versiones muestran `No issues found.` TFLint reporta archivo, línea, regla y severidad. No reemplaza `fmt`, `validate` o `plan`.

### tfenv: cambiar la versión de Terraform

`tfenv` instala y cambia versiones de Terraform. Su documentación indica soporte de Windows a través de Git Bash; no presupongas que estará disponible directamente en PowerShell.

```bash
tfenv list-remote
tfenv install 1.17.3
tfenv use 1.17.3
tfenv list
terraform version
```

`tfenv install` sin versión puede resolver la versión de `.terraform-version` o la más reciente disponible. Para proyectos reproducibles fija la versión. El argumento `required_version` del código restringe qué Terraform es compatible; `tfenv` cambia el binario instalado.

Salida ficticia de `tfenv list`:

```text
  1.16.2
* 1.17.3 (set by C:/proyecto/.terraform-version)
```

extra plugin extra https://registry.terraform.io/modules/eanselmi/ec2-rds-scheduler/aws/latest

## 19. Referencias

- [Terraform CLI y comandos](https://developer.hashicorp.com/terraform/cli/commands)
- [Flujo de trabajo CLI](https://developer.hashicorp.com/terraform/cli/run)
- [init](https://developer.hashicorp.com/terraform/cli/commands/init), [plan](https://developer.hashicorp.com/terraform/cli/commands/plan), [apply](https://developer.hashicorp.com/terraform/cli/commands/apply)
- [Variables](https://developer.hashicorp.com/terraform/language/block/variable), [tipos](https://developer.hashicorp.com/terraform/language/expressions/types)
- [Data sources](https://developer.hashicorp.com/terraform/language/data-sources), [providers](https://developer.hashicorp.com/terraform/language/block/provider), [outputs](https://developer.hashicorp.com/terraform/language/block/output)
- [count](https://developer.hashicorp.com/terraform/language/meta-arguments/count), [lifecycle](https://developer.hashicorp.com/terraform/language/meta-arguments/lifecycle), [dynamic blocks](https://developer.hashicorp.com/terraform/language/expressions/dynamic-blocks)
- [Provisioners](https://developer.hashicorp.com/terraform/language/provisioners)
- [State](https://developer.hashicorp.com/terraform/language/state), [comandos state](https://developer.hashicorp.com/terraform/cli/commands/state), [importación](https://developer.hashicorp.com/terraform/language/import)
- [Workspaces](https://developer.hashicorp.com/terraform/cli/workspaces), [backend S3](https://developer.hashicorp.com/terraform/language/backend/s3)
- [Módulos](https://developer.hashicorp.com/terraform/language/modules) y [uso de módulos](https://developer.hashicorp.com/terraform/language/modules/configuration)
- [Infracost CLI](https://www.infracost.io/docs/features/cli_commands/)
- [tfsec y migración a Trivy](https://github.com/aquasecurity/tfsec)
- [TFLint](https://github.com/terraform-linters/tflint)
- [tfenv](https://github.com/tfutils/tfenv)
- [Módulo eanselmi/ec2-rds-scheduler/aws](https://registry.terraform.io/modules/eanselmi/ec2-rds-scheduler/aws/latest)

