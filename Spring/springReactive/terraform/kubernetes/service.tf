# El Service interno resuelve por nombre y reparte tráfico entre los pods listos.
resource "kubernetes_service_v1" "aplicacion" {
  metadata {
    name      = local.config.aplicacion
    namespace = local.config.namespace
  }
  spec {
    type     = "ClusterIP"
    selector = local.etiquetas
    port {
      name        = "http"
      port        = local.config.puerto
      target_port = "http"
    }
  }
}
