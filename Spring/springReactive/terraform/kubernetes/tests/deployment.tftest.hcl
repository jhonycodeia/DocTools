# Simula el acceso a Kubernetes para comprobar el plan sin un clúster corriendo.
mock_provider "kubernetes" {}

# Usa salidas de ejemplo del proyecto que aprovisiona AWS.
override_data {
  target = data.terraform_remote_state.infraestructura
  values = {
    outputs = {
      kubernetes = {
        cluster         = "spring-reactive-lab"
        region          = "us-east-1"
        namespace       = "spring-reactive"
        cuenta_servicio = "spring-reactive"
        aplicacion      = "spring-reactive"
        imagen          = "123456789012.dkr.ecr.us-east-1.amazonaws.com/spring-reactive-lab:0.1.0"
        puerto          = 8080
        entorno = {
          SPRING_PROFILES_ACTIVE = "cloudwatch,sqs"
          SPRING_R2DBC_URL       = "r2dbc:postgresql://aurora.example:5432/spring_reactive"
        }
      }
    }
  }
}

# Verifica cantidad de pods, exposición interna y uso del secreto de base de datos.
run "plan_del_deployment" {
  command = plan

  assert {
    condition     = tonumber(kubernetes_deployment_v1.aplicacion.spec[0].replicas) == 3
    error_message = "El laboratorio requiere tres réplicas del mismo microservicio."
  }

  assert {
    condition     = kubernetes_service_v1.aplicacion.spec[0].type == "ClusterIP"
    error_message = "El servicio del ejercicio debe estar disponible dentro del clúster."
  }

  assert {
    condition     = one(kubernetes_deployment_v1.aplicacion.spec[0].template[0].spec[0].container[0].env_from).secret_ref[0].name == "spring-reactive-db"
    error_message = "El microservicio debe leer el Secret de Aurora al iniciar."
  }
}

# Asegura que el operador puede cambiar la escala desde las variables del Deployment.
run "plan_con_escala_personalizada" {
  command = plan

  variables {
    replicas = 4
  }

  assert {
    condition     = tonumber(kubernetes_deployment_v1.aplicacion.spec[0].replicas) == 4
    error_message = "El Deployment debe usar el número de réplicas solicitado."
  }
}
