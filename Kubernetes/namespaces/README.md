# Namespace y DNS

[Inicio](../README.md) · [Roles](../roles/README.md) · [Cuotas](../limit/README.md) · [Detalle](../detalles/configuracion/README.md)

Un Namespace (`v1`, global) permite que nombres de recursos como Pods o Services se repitan en distintos ámbitos. También es un punto de aplicación para políticas, cuotas y roles. El tráfico entre namespaces se regula con [NetworkPolicy](../networkpolicy/README.md).

| Namespace inicial | Función |
| --- | --- |
| `default` | Destino usual si no se fija un namespace en el contexto o en el comando |
| `kube-system` | Componentes de Kubernetes como CoreDNS |
| `kube-public` | Espacio de datos públicos por convención, sujeto a permisos reales |
| `kube-node-lease` | Leases usadas para latidos de nodos |

```powershell
kubectl apply -f namespaces/ejemplos/ns.yaml
kubectl get namespaces --show-labels
kubectl describe namespace/development
kubectl create namespace test-ns
kubectl run podtest4 --image=nginx:alpine -n test-ns
kubectl get pods -n test-ns -o wide
kubectl get pods -A
kubectl label namespace test-ns equipo=demo --overwrite
kubectl delete pod/podtest4 -n test-ns
kubectl delete namespace/test-ns
kubectl delete -f namespaces/ejemplos/ns.yaml
```

`kubectl create namespace test-ns --dry-run=client -o yaml` genera un manifiesto. `kubectl config set-context --current --namespace=dev` cambia el valor por defecto local, y `kubectl config set-context --current --namespace=default` lo restaura. `kubectl edit namespace/development` sirve para metadatos editables como etiquetas. Cuando `Terminating` perdura, revisa los objetos bloqueados y sus finalizers.

## Dos entornos y acceso por DNS

[envs-ns.yaml](ejemplos/envs-ns.yaml) crea `dev` y `prod` con sus Deployments. Si te pertenecen ambos namespaces, puedes aplicar y, tras la práctica, borrar el mismo archivo. Los namespaces pueden albergar otras prácticas de este repositorio, por lo que conviene separar los ejercicios.

```powershell
minikube image build -t k8s-hands-on:v2 laboratorios/aplicacion/backend
kubectl apply -f namespaces/ejemplos/ns-and-dns.yaml
kubectl -n ci rollout status deployment/backend-k8s-hands-on --timeout=120s
kubectl get svc -n ci
kubectl run prueba-dns -n default --image=busybox:1.37 --restart=Never --rm -i --command -- nslookup backend-k8s-hands-on.ci.svc.cluster.local
kubectl run prueba-http -n default --image=busybox:1.37 --restart=Never --rm -i --command -- wget -qO- http://backend-k8s-hands-on.ci.svc.cluster.local/
kubectl delete -f namespaces/ejemplos/ns-and-dns.yaml
```

En el mismo namespace, `backend-k8s-hands-on` debería resolver. En otro usa `backend-k8s-hands-on.ci` o el FQDN. El nombre por defecto acaba en `svc.cluster.local`, pero el dominio es configurable. La respuesta de la aplicación contiene `time` y `hostname`. Consulta [el laboratorio de aplicación](../laboratorios/aplicacion/README.md) para construir la imagen en otro perfil.

[Namespaces](https://kubernetes.io/docs/concepts/overview/working-with-objects/namespaces/) · [DNS para Services y Pods](https://kubernetes.io/docs/concepts/services-networking/dns-pod-service/).
