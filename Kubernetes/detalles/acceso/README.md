# Detalles de autenticación y autorización

[Inicio](../../README.md) · [Grupos de API](../README.md) · [Laboratorio RBAC](../../roles/README.md)

| Kind | API | Alcance y operación |
| --- | --- | --- |
| ServiceAccount | `v1` | Namespace. Identidad persistida y generación de token vía subrecurso |
| Role / RoleBinding | `rbac.authorization.k8s.io/v1` | Namespace. Permisos y asignación |
| ClusterRole / ClusterRoleBinding | `rbac.authorization.k8s.io/v1` | Global. Reglas globales o reutilizables y asignación en todo el clúster |
| SelfSubjectReview | `authentication.k8s.io/v1` | Global. Devuelve identidad autenticada actual |
| TokenReview | `authentication.k8s.io/v1` | Global. Valida un token recibido y las audiencias si se piden |
| LocalSubjectAccessReview | `authorization.k8s.io/v1` | Namespace. Comprueba una acción de un sujeto en ese namespace |
| SelfSubjectAccessReview | `authorization.k8s.io/v1` | Global. Comprueba una acción de la identidad actual |
| SelfSubjectRulesReview | `authorization.k8s.io/v1` | Global. Devuelve reglas conocidas de la identidad en un namespace indicado |
| SubjectAccessReview | `authorization.k8s.io/v1` | Global. Comprueba si un sujeto indicado puede ejecutar una acción |

Las APIs Review se envían como peticiones de creación y responden inmediatamente. Para verificar un permiso individual, consulta `status.allowed`, `status.denied` y `status.reason`. Una salida de `SelfSubjectRulesReview` puede avisar que es incompleta, por lo que para una decisión usa una consulta sobre la acción concreta. Estas operaciones requieren sus propios permisos según el tipo.

```powershell
kubectl auth whoami -o yaml
kubectl auth can-i get pods -n default
kubectl auth can-i get pods --subresource=log -n default
kubectl auth can-i create pods --subresource=exec -n default
kubectl auth can-i get /healthz
kubectl auth can-i --list -n default
kubectl api-resources --api-group=authorization.k8s.io
kubectl get roles,rolebindings,serviceaccounts -n default
kubectl get clusterrolebindings -o wide
```

Ejemplo de una solicitud de revisión propia, sin persistencia:

```powershell
@'
apiVersion: authorization.k8s.io/v1
kind: SelfSubjectAccessReview
spec:
  resourceAttributes:
    namespace: default
    verb: get
    resource: pods
'@ | kubectl create -f - -o yaml
```

`TokenReview` valida la credencial y, si corresponde, las audiencias y la identidad. La aplicación que lo invoca debe tratar la entrada como sensible y comprobar la respuesta. `kubectl create token` usa `TokenRequest`, que emite un token para ServiceAccount en lugar de revisarlo.

[Autenticación](https://kubernetes.io/docs/reference/access-authn-authz/authentication/) · [Autorización](https://kubernetes.io/docs/reference/access-authn-authz/authorization/) · [RBAC](https://kubernetes.io/docs/reference/access-authn-authz/rbac/).
