# Detalles de red y descubrimiento

[Inicio](../../README.md) · [Grupos de API](../README.md)

| Kind | API en 1.36 | Alcance y función |
| --- | --- | --- |
| Service | `v1` | Namespace. DNS y acceso estable a destinos de red |
| EndpointSlice | `discovery.k8s.io/v1` | Namespace. Inventario particionado de direcciones, puertos y condiciones |
| Endpoints | `v1` | Namespace. API heredada de destinos, obsoleta desde 1.33 |
| Ingress | `networking.k8s.io/v1` | Namespace. Reglas HTTP/S |
| IngressClass | `networking.k8s.io/v1` | Global. Identifica al controlador y sus parámetros opcionales |
| NetworkPolicy | `networking.k8s.io/v1` | Namespace. Reglas aditivas de entrada/salida de Pods |
| IPAddress | `networking.k8s.io/v1` | Global. Representa la reserva de una dirección, normalmente gestionada por el asignador de Services |
| ServiceCIDR | `networking.k8s.io/v1` | Global. Anuncia rangos CIDR de donde el asignador toma ClusterIPs |

## Del Service al Pod

```powershell
kubectl get svc,ingress,networkpolicy -A
kubectl get ingressclass
kubectl get endpointslices -A
kubectl get endpointslices -n default -l kubernetes.io/service-name=my-service -o yaml
kubectl explain endpointslice.endpoints.conditions
kubectl api-resources --api-group=networking.k8s.io
kubectl get servicecidrs,ipaddresses
```

`EndpointSlice` contiene `addressType`, `ports` comunes a ese conjunto y `endpoints[]` con direcciones, `targetRef` y condiciones. Con un Service con selector, el controlador suele administrar el slice y le pone la etiqueta `kubernetes.io/service-name`. Un Service sin selector puede complementarse con un EndpointSlice mantenido por el responsable de los destinos. Evita alterar slices generados por otros controladores. `ready`, `serving` y `terminating` permiten distinguir si el endpoint debe recibir solicitudes y si está terminando.

## Gestión de rangos y tráfico

`kubectl describe servicecidr/kubernetes` muestra el rango inicial donde el asignador está disponible, y `kubectl describe ipaddress/DIRECCION` identifica el objeto padre. Revisar superposición de rangos y dependencias de IP forma parte de la administración del clúster. Estos objetos suelen consultarse en diagnósticos, mientras que las prácticas de aplicación operan con Service, Ingress y NetworkPolicy.

| Nivel | Qué probar |
| --- | --- |
| L3/L4 | [Service y EndpointSlices](../../service/README.md), [NetworkPolicy](../../networkpolicy/README.md) |
| HTTP/S | [Ingress por host y ruta](../../ingress/README.md) |
| Nombres | [DNS de Services entre namespaces](../../namespaces/README.md) |

[EndpointSlice](https://kubernetes.io/docs/concepts/services-networking/endpoint-slices/) · [Deprecación de Endpoints](https://kubernetes.io/blog/2025/04/24/endpoints-deprecation/) · [Extender rangos de Service IP](https://kubernetes.io/docs/tasks/network/extend-service-ip-ranges/).
