# El ServiceAccount recibe el rol AWS mediante la asociación Pod Identity de EKS.
resource "kubernetes_service_account_v1" "aplicacion" {
  metadata {
    name      = local.config.cuenta_servicio
    namespace = local.config.namespace
  }

  lifecycle {
    precondition {
      condition     = local.config.cluster != null
      error_message = "Aplica primero la infraestructura AWS del directorio padre."
    }
  }
}

# El Deployment mantiene el número solicitado de pods con la misma imagen.
resource "kubernetes_deployment_v1" "aplicacion" {
  metadata {
    name      = local.config.aplicacion
    namespace = local.config.namespace
    labels    = local.etiquetas
  }

  spec {
    replicas               = var.replicas
    revision_history_limit = 3

    selector {
      match_labels = local.etiquetas
    }

    # Crea un pod de la revisión nueva antes de retirar uno que esté listo.
    strategy {
      type = "RollingUpdate"
      rolling_update {
        max_surge       = "1"
        max_unavailable = "0"
      }
    }

    template {
      metadata {
        labels = local.etiquetas
      }

      spec {
        service_account_name = kubernetes_service_account_v1.aplicacion.metadata[0].name

        # Reparte las réplicas entre los nodos cuando haya capacidad disponible.
        topology_spread_constraint {
          max_skew           = 1
          topology_key       = "kubernetes.io/hostname"
          when_unsatisfiable = "ScheduleAnyway"
          label_selector {
            match_labels = local.etiquetas
          }
        }

        container {
          name  = local.config.aplicacion
          image = local.config.imagen

          # Ejecuta Java con el mismo usuario sin privilegios de la imagen.
          security_context {
            run_as_non_root            = true
            run_as_user                = 10001
            allow_privilege_escalation = false
            capabilities {
              drop = ["ALL"]
            }
          }

          port {
            name           = "http"
            container_port = local.config.puerto
          }

          # Carga región, perfiles, URL R2DBC y cola desde la configuración de AWS.
          dynamic "env" {
            for_each = local.entorno
            content {
              name  = env.key
              value = env.value
            }
          }

          # Lee las credenciales de Aurora del Secret preparado antes del despliegue.
          env_from {
            secret_ref {
              name = "spring-reactive-db"
            }
          }

          # Define la capacidad reservada y el máximo que puede usar cada pod.
          resources {
            requests = { cpu = "200m", memory = "384Mi" }
            limits   = { cpu = "1", memory = "1024Mi" }
          }

          # Concede a Spring tiempo de arranque antes de habilitar las otras sondas.
          startup_probe {
            http_get {
              path = "/actuator/health/liveness"
              port = "http"
            }
            period_seconds    = 5
            failure_threshold = 24
          }

          # Admite tráfico cuando la aplicación y sus dependencias están sanas.
          readiness_probe {
            http_get {
              path = "/actuator/health"
              port = "http"
            }
            period_seconds = 5
          }

          # Reinicia Java si falla la comprobación interna de vida.
          liveness_probe {
            http_get {
              path = "/actuator/health/liveness"
              port = "http"
            }
            period_seconds = 10
          }
        }
      }
    }
  }

  wait_for_rollout = true
}

