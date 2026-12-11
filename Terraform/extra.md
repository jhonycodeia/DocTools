terraform init
terraform init -upgrade
# inicia proyecto con los providers

terraform plan
terraform plan --out s3.plan
terraform plan --var ohio_cidr="10.20.0.0/16"
terraform plan --var-file jhony.tfvars
# crea el plan el que sin como , se ejecuta cada que cambia codigo es inmutable

terraform apply
terraform apply s3.plan
terraform apply --auto-aprove=true
terraform apply --target aws_subnet.public_subnet
terraform apply --replace=aws_instance.public_instance
# comando destructivo no recomendado crea y ejecuta plan

terraform destroy
# destruye todo el plan y archivos

terraform show 
terraform show --json
terraform show $recurso
# ver los recursos que creo

terraform providers
# ver provider configurados

terraform fmt
terraform fmt local.tf
# hacer formato a los archivos

terraform validate
terraform validate local.tf
# revisa los archivos esta en sintaxis

bash
export TF_VAR_virginia_cidr="10.10.0.0/16"
unset TF_VAR_virginia_cidr
# variable de entorno usa sufijo TF_VAR

export TF_LOG="TRACE"
export TF_LOG="DEBUG"
export TF_LOG="INFO"
export TF_LOG_PATH="logs.txt"
unset TF_LOG
unset TF_LOG_PATH
# muestra logs y archivo logs

nombre de archivo definicio de variables
# terraform.tfvars terraform.tfvars.json  *.auto.tfvars *.auto.tfvars.json

terraform output
terraform output linux_public_ip
# validar los output

terraform graph
terraform graph | dot -Tsvg > graph.svg
# crea una imagen dependencias

terraform state list
# lista recursos desplegados

terraform state show $recurso.name
# detalles de los recursos

terraform state mv $origen $destiono
terraform state mv aws_subnet.public_subnet ws_subnet.public_subnet_primary
terraform state pull > terraform.tfstate
# mover recursos en estado

terraform state rm aws_instance.public_instance
# eliminar un recurso del codigo de instancia pero no de aws

terraform taint aws_instance.public_instance
terraform untaint aws_instance.public_instance
# quemar un recurso o manchar

terraform import aws_instance.mywebserver $id
# carga recursos en stage de terraforms

terraform workspace select default
terraform workspace list
terraform workspace new $id
terraform workspace delete $id
# manejo de workpace para varios ambiente dev y stage

terraform console
# terminal para valdir funciones


## si lees esto son plugis debe buscalar internet y buscar infomacion para documentar
plugins infracost

infracost breakdown --path .
# comando

plugins tfsec

tfsec
# comando

plugins tflint

tflint --init
tflint
# comando

plugins tfenv

tfenv install
tfenv list
tfenv use
# comando

plugin extra https://registry.terraform.io/modules/eanselmi/ec2-rds-scheduler/aws/latest


conectar
ssh -i mykey.pem ec2-user@44.223.25.103