# Identidades, usuarios y RBAC

[Inicio](../README.md) · [Namespaces](../namespaces/README.md) · [Detalle RBAC y autenticación](../detalles/acceso/README.md) · [Certificados](../detalles/certificados/README.md)

La autenticación establece quién realiza una solicitud. La autorización comprueba si esa identidad tiene permiso. Kubernetes asocia usuarios humanos a certificados, OIDC u otros autenticadores. Las identidades de aplicaciones suelen ser `ServiceAccount`. RBAC agrega permisos de varias reglas y bindings.

| Recurso | Alcance | Finalidad |
| --- | --- | --- |
| Role | Namespace | Conjunto de permisos namespaced |
| ClusterRole | Global | Permisos reutilizables sobre recursos namespaced, globales o rutas no asociadas a recursos |
| RoleBinding | Namespace | Liga un Role del mismo namespace o un ClusterRole y acota el permiso a su namespace |
| ClusterRoleBinding | Global | Liga un ClusterRole y concede sus permisos con alcance global |
| ServiceAccount | Namespace | Identidad `system:serviceaccount:NAMESPACE:NOMBRE` para workloads |

En `rules`, usa `apiGroups: [""]` para core y `["apps"]` para Deployments. Los recursos son plurales, por ejemplo `pods`, o subrecursos como `pods/log` y `pods/exec`. Usa verbos como `get`, `list`, `watch` o `create` según la operación. `resourceNames` restringe nombres para verbos compatibles. En `subjects` elige `User`, `Group` o `ServiceAccount`. `roleRef` es inmutable y cambiarlo requiere reemplazar el binding con los permisos correspondientes.

## Laboratorio con ServiceAccount y usuario

```powershell
kubectl apply -f roles/ejemplos/ricardo-pods.yaml -f roles/ejemplos/ServiceAccount/sa.yaml
kubectl get role,rolebinding,serviceaccount -n default
kubectl describe role/pod-reader -n default
kubectl describe rolebinding/read-pods -n default
kubectl describe serviceaccount/my-sa -n default
kubectl get clusterroles,clusterrolebindings
kubectl auth whoami
kubectl auth can-i get pods -n default --as=ricardo
kubectl auth can-i delete pods -n default --as=ricardo
kubectl auth can-i list deployments.apps -n default --as=system:serviceaccount:default:my-sa
kubectl auth can-i --list -n default --as=system:serviceaccount:default:my-sa
```

En un perfil limpio, las tres preguntas explícitas dan `yes`, `no` y `yes`. `--as` prueba impersonación desde una identidad autorizada para ello. La prueba verifica permisos, mientras que `auth whoami` muestra la identidad usada para autenticar la sesión. Para clientes de corta duración, `kubectl create token my-sa -n default --duration=10m` solicita un token con la duración que permita el API server. Es una credencial sensible. Los Pods pueden usar tokens proyectados y rotados, y `automountServiceAccountToken: false` evita montarlos automáticamente cuando la aplicación no los necesita.

## Plantillas y ejemplos adicionales

```powershell
kubectl create role lector-pods --verb=get,list,watch --resource=pods -n default --dry-run=client -o yaml
kubectl create rolebinding lectores --role=lector-pods --user=ricardo --group=dev -n default --dry-run=client -o yaml
kubectl create clusterrole lector-nodos --verb=get,list --resource=nodes --dry-run=client -o yaml
kubectl create clusterrolebinding lectores-nodos --clusterrole=lector-nodos --group=operacion --dry-run=client -o yaml
kubectl create serviceaccount consulta -n default --dry-run=client -o yaml
kubectl auth reconcile -f roles/ejemplos/ricardo-pods.yaml --dry-run=server
kubectl delete -f roles/ejemplos/ricardo-pods.yaml -f roles/ejemplos/ServiceAccount/sa.yaml
```

- [cm-role.yaml](ejemplos/cm-role.yaml) concede a Ricardo operaciones sobre ConfigMaps en `dev`.
- [clusterrole-ricardo.yaml](ejemplos/clusterrole-ricardo.yaml) da lectura de Pods en todo el clúster. Al aplicar el binding, `kubectl auth can-i list pods --as=ricardo -A` debería dar `yes` en el lab.
- [group-role.yaml](ejemplos/group-role.yaml) da permisos al grupo autenticado `dev`. La prueba `kubectl auth can-i list services -n default --as=ricardo --as-group=dev` añade ese grupo para la solicitud.
- El [ejemplo histórico de cluster-admin](archivo/cluster-admin.yaml.txt) ilustra el alcance total del binding. Los ejercicios usan permisos específicos.

Haz los cambios con `kubectl apply -f archivo`, `diff` y `edit` para campos editables. Elimina solo los archivos que aplicaste. Inspecciona `rules` y `subjects` con `get -o yaml`. `kubectl auth reconcile` está diseñado para estos objetos; opciones como `--remove-extra-permissions` y `--remove-extra-subjects` eliminan valores que no figuren en los manifiestos, así que revisa el dry-run. Para autenticar un usuario real con una CSR aprobada en el laboratorio, sigue la [guía de certificados](../detalles/certificados/README.md).

[Autenticación](https://kubernetes.io/docs/reference/access-authn-authz/authentication/) · [RBAC](https://kubernetes.io/docs/reference/access-authn-authz/rbac/) · [ServiceAccounts](https://kubernetes.io/docs/concepts/security/service-accounts/).
