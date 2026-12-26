# HorizontalPodAutoscaler y PodDisruptionBudget

[Inicio](../README.md) · [Deployment](../deployment/README.md) · [Requests y límites](../limit/README.md) · [Detalle](../detalles/cargas/README.md)

Un HPA (`autoscaling/v2`, namespaced) modifica la cantidad de réplicas de una carga con subrecurso `scale`. Con CPU porcentual, la utilización se calcula sobre los requests. Un PDB (`policy/v1`, namespaced) limita desalojos voluntarios, como un drain que use Eviction API. La muerte imprevista de un nodo y los reemplazos propios de una actualización del Deployment tienen reglas distintas.

| Recurso | Campos clave |
| --- | --- |
| HPA | `scaleTargetRef`, `minReplicas`, `maxReplicas`, `metrics`, `behavior` |
| PDB | `selector` y uno de `minAvailable` o `maxUnavailable`. Ambos admiten números o porcentajes |
| Estado HPA | `currentMetrics`, `currentReplicas`, `desiredReplicas` y condiciones |
| Estado PDB | `currentHealthy`, `desiredHealthy` y `disruptionsAllowed` |

## Observar escalado y presupuesto

El siguiente archivo incluye un servidor web con requests, Service, HPA y PDB. La práctica funciona con el contexto `minikube` y namespace `default`.

```powershell
minikube -p minikube addons enable metrics-server
kubectl apply -f autoscaling/ejemplos/hpa-pdb.yaml
kubectl rollout status deployment/web-escalable --timeout=120s
kubectl get apiservice v1beta1.metrics.k8s.io
kubectl get hpa,pdb
kubectl describe hpa/web-escalable
kubectl describe pdb/web-escalable
kubectl top pods -l app=web-escalable
kubectl get hpa/web-escalable -w
```

Las primeras métricas tardan en aparecer. Mientras esperas puedes ver `<unknown>`. Desde otra terminal puedes generar tráfico por un tiempo acotado:

```powershell
kubectl run carga-hpa --image=busybox:1.37 --restart=Never --command -- sh -c 'for i in 1 2 3 4; do (while true; do wget -qO /dev/null http://web-escalable/; done) & done; wait'
kubectl get pods -l app=web-escalable
kubectl delete pod/carga-hpa
kubectl delete -f autoscaling/ejemplos/hpa-pdb.yaml
```

El aumento depende de la capacidad del clúster, la carga y el intervalo de recolección. Para que produzca una demostración con menos tráfico, puedes bajar el `averageUtilization` en el ejemplo. `kubectl autoscale deployment web-escalable --min=2 --max=5 --cpu=60% --dry-run=client -o yaml` genera un HPA con el cliente v1.36. `kubectl create pdb demo --selector=app=web-escalable --min-available=1 --dry-run=client -o yaml` genera un presupuesto. `edit hpa` y `edit pdb` modifican los campos permitidos. Evita reimponer `spec.replicas` mediante `apply` mientras un HPA controla el Deployment.

[HPA](https://kubernetes.io/docs/tasks/run-application/horizontal-pod-autoscale/) · [Presupuestos de interrupción](https://kubernetes.io/docs/tasks/run-application/configure-pdb/).
