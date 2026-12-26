# NetworkPolicy

[Inicio](../README.md) · [Service](../service/README.md) · [Detalle de red](../detalles/red/README.md)

NetworkPolicy (`networking.k8s.io/v1`, namespaced) expresa qué conexiones entran o salen de los Pods que selecciona. Requiere un CNI que la implemente. Las políticas se combinan por unión de permisos y, para conectar dos Pods aislados, deben permitir tanto el egress del origen como el ingress del destino.

| Campo | Uso |
| --- | --- |
| `podSelector` | Pods a los que se aplica en el namespace de la política |
| `policyTypes` | `Ingress`, `Egress` o ambos |
| `ingress[].from` / `egress[].to` | Origen y destino. Selecciona por Pods, namespaces o `ipBlock` |
| `ports` | Protocolo, puerto y `endPort` cuando el CNI lo admite |
| `ingress: []` | Ningún permiso de entrada para los Pods seleccionados por esa política |

Dentro de una misma entrada, `namespaceSelector` junto con `podSelector` selecciona Pods del conjunto de namespaces. Dos elementos de lista independientes expresan alternativas. Si aíslas egress, considera DNS y los destinos que la aplicación necesita.

## Laboratorio

```powershell
minikube start -p redes --driver=docker --cni=calico
kubectl --context=redes apply -f networkpolicy/ejemplos/web-aislada.yaml
kubectl --context=redes -n red-lab rollout status deployment/web-aislada --timeout=120s
kubectl --context=redes -n red-lab get networkpolicy
kubectl --context=redes -n red-lab describe networkpolicy/solo-cliente-autorizado
kubectl --context=redes -n red-lab run permitido --labels=acceso=permitido --image=busybox:1.37 --restart=Never --rm -i --command -- wget -T 5 -qO- http://web-aislada/
kubectl --context=redes -n red-lab run bloqueado --labels=acceso=bloqueado --image=busybox:1.37 --restart=Never --rm -i --command -- wget -T 5 -qO- http://web-aislada/
```

La primera petición devuelve la página de Nginx y la segunda debe agotar el tiempo con la política aplicada. Si ambas responden, verifica el plugin y las etiquetas. Si ambas fallan, usa `kubectl --context=redes -n red-lab get endpointslices` y revisa DNS, namespace y puertos. Para inspeccionar el manifiesto servido usa `get netpol -o yaml` y para modificarlo usa `apply` o `edit`. Elimina la práctica con `kubectl --context=redes delete -f networkpolicy/ejemplos/web-aislada.yaml` y restaura el contexto con `kubectl config use-context minikube`.

[NetworkPolicy](https://kubernetes.io/docs/concepts/services-networking/network-policies/) · [Calico en Minikube](https://minikube.sigs.k8s.io/docs/handbook/network_policy/).
