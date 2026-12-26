# Service

[Inicio](../README.md) · [Namespaces](../namespaces/README.md) · [Ingress](../ingress/README.md) · [Detalle de red](../detalles/red/README.md)

Un Service (`v1`, namespaced) da una dirección y un nombre estables a un conjunto de destinos. Con selector, Kubernetes publica EndpointSlices con Pods coincidentes. El nombre corto funciona desde el mismo namespace. Para otros namespaces usa `servicio.namespace` o el nombre completo `servicio.namespace.svc.cluster.local` cuando ese sea el dominio del clúster.

| Tipo | Cómo se usa |
| --- | --- |
| `ClusterIP` | IP virtual interna. Valor por defecto |
| `NodePort` | También expone un puerto de cada nodo, típicamente entre 30000 y 32767 |
| `LoadBalancer` | Pide un balanceador a la integración del clúster. Minikube utiliza `tunnel` |
| `ExternalName` | Crea un alias DNS CNAME a `spec.externalName` |
| Headless | `clusterIP: None`. DNS devuelve las direcciones de los destinos en lugar de una IP virtual |

`port` es el puerto del Service. `targetPort` es el puerto o nombre de puerto en el destino. `nodePort` es el puerto del nodo. Nombra los puertos si hay más de uno y usa `protocol: TCP`, `UDP` o `SCTP` donde corresponda. `sessionAffinity: ClientIP` habilita afinidad y `externalTrafficPolicy: Local` cambia la entrega del tráfico externo a destinos locales.

## ClusterIP y NodePort

```powershell
kubectl apply -f service/ejemplos/svc.yaml -f service/ejemplos/node.yaml
kubectl rollout status deployment/service-front --timeout=120s
kubectl rollout status deployment/service-backend --timeout=120s
kubectl get svc -o wide
kubectl describe svc/my-service
kubectl get endpointslices -l kubernetes.io/service-name=my-service -o wide
kubectl run cliente-svc --image=busybox:1.37 --restart=Never --rm -i --command -- wget -qO- http://my-service:8080/
kubectl port-forward svc/my-service 8080:8080
```

Desde una terminal distinta, `minikube service my-service1 --url -n default` imprime una URL para el NodePort. Usa `curl.exe URL_IMPRESA` para probarla. Si creaste otro namespace, indícalo en la consulta a Minikube.

```powershell
kubectl expose deployment service-front --name=demo-balancer --type=LoadBalancer --port=80 --target-port=80
kubectl get svc/demo-balancer -w
```

`minikube tunnel` en otra terminal asigna o habilita la dirección. Puedes generar un Service con `kubectl create service clusterip plantilla --tcp=80:8080 --dry-run=client -o yaml`. Los subcomandos `nodeport`, `loadbalancer` y `externalname` generan esos tipos. Ajusta selectores con un manifiesto o `kubectl edit svc/my-service`. Campos como el `clusterIP` asignado son generalmente inmutables.

```powershell
kubectl delete svc/demo-balancer --ignore-not-found
kubectl delete -f service/ejemplos/svc.yaml -f service/ejemplos/node.yaml
```

Si faltan destinos, comprueba `kubectl get pods --show-labels` y `kubectl describe endpointslice`. Un endpoint puede existir con `conditions.ready=false` por una probe. Si DNS resuelve pero la conexión falla, prueba primero el puerto real de la aplicación y luego el Service. Consulta el [StatefulSet con Service headless](../workloads/ejemplos/statefulset.yaml) para ver una aplicación de `clusterIP: None`.

[Service de Kubernetes](https://kubernetes.io/docs/concepts/services-networking/service/) · [EndpointSlices](https://kubernetes.io/docs/concepts/services-networking/endpoint-slices/).
