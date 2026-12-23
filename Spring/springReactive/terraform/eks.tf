# Rol del plano de control que permite a EKS administrar sus recursos AWS.
resource "aws_iam_role" "eks" {
  name = "${local.nombre}-eks-cluster"
  assume_role_policy = jsonencode({
    Version   = "2012-10-17"
    Statement = [{ Effect = "Allow", Action = "sts:AssumeRole", Principal = { Service = "eks.amazonaws.com" } }]
  })
}

resource "aws_iam_role_policy_attachment" "eks" {
  role       = aws_iam_role.eks.name
  policy_arn = "arn:${data.aws_partition.actual.partition}:iam::aws:policy/AmazonEKSClusterPolicy"
}

# Plano de control de Kubernetes. La API pública queda limitada al CIDR de los operadores.
resource "aws_eks_cluster" "laboratorio" {
  name                      = local.nombre
  role_arn                  = aws_iam_role.eks.arn
  version                   = var.eks_version
  enabled_cluster_log_types = ["api", "audit", "authenticator"]

  access_config {
    authentication_mode                         = "API"
    bootstrap_cluster_creator_admin_permissions = true
  }

  vpc_config {
    subnet_ids              = [for subnet in aws_subnet.publica : subnet.id]
    endpoint_private_access = true
    endpoint_public_access  = true
    public_access_cidrs     = var.cidrs_acceso
  }

  depends_on = [aws_iam_role_policy_attachment.eks, aws_cloudwatch_log_group.eks]
}

# Rol EC2 para registrar nodos, obtener imágenes y conectar la red de los pods.
resource "aws_iam_role" "nodos_eks" {
  name = "${local.nombre}-eks-node"
  assume_role_policy = jsonencode({
    Version   = "2012-10-17"
    Statement = [{ Effect = "Allow", Action = "sts:AssumeRole", Principal = { Service = "ec2.amazonaws.com" } }]
  })
}

resource "aws_iam_role_policy_attachment" "nodos_eks" {
  for_each = toset([
    "AmazonEKSWorkerNodePolicy", "AmazonEC2ContainerRegistryPullOnly", "AmazonEKS_CNI_Policy"
  ])

  role       = aws_iam_role.nodos_eks.name
  policy_arn = "arn:${data.aws_partition.actual.partition}:iam::aws:policy/${each.value}"
}

# Grupo de nodos clásico con EC2 bajo demanda. Kubernetes programa los pods sobre estos nodos.
resource "aws_eks_node_group" "laboratorio" {
  cluster_name    = aws_eks_cluster.laboratorio.name
  node_group_name = "laboratorio"
  node_role_arn   = aws_iam_role.nodos_eks.arn
  subnet_ids      = [for subnet in aws_subnet.publica : subnet.id]
  capacity_type   = "ON_DEMAND"
  instance_types  = [var.eks_tipo_instancia]
  ami_type        = "AL2023_x86_64_STANDARD"
  disk_size       = 20

  scaling_config {
    desired_size = var.eks_nodos_deseados
    min_size     = var.eks_nodos_minimos
    max_size     = var.eks_nodos_maximos
  }

  depends_on = [aws_iam_role_policy_attachment.nodos_eks, aws_route_table_association.publica]
}

# El agente entrega credenciales temporales a los pods mediante Pod Identity.
resource "aws_eks_addon" "identidad" {
  cluster_name = aws_eks_cluster.laboratorio.name
  addon_name   = "eks-pod-identity-agent"

  depends_on = [aws_eks_node_group.laboratorio]
}

# Identidad del microservicio, separada del rol de infraestructura de los nodos.
resource "aws_iam_role" "pod_eks" {
  name = "${local.nombre}-eks-pod"
  assume_role_policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Effect    = "Allow"
      Action    = ["sts:AssumeRole", "sts:TagSession"]
      Principal = { Service = "pods.eks.amazonaws.com" }
    }]
  })
}

resource "aws_iam_role_policy" "pod_eks" {
  name = "publicar-metricas-y-eventos"
  role = aws_iam_role.pod_eks.id

  # Restringe la publicación a la cola y al espacio de nombres de este laboratorio.
  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      { Effect = "Allow", Action = "sqs:SendMessage", Resource = aws_sqs_queue.eventos.arn },
      {
        Effect    = "Allow"
        Action    = "cloudwatch:PutMetricData"
        Resource  = "*"
        Condition = { StringEquals = { "cloudwatch:namespace" = local.namespace_metricas } }
      }
    ]
  })
}

# Vincula la identidad al ServiceAccount que administra la segunda raíz Terraform.
resource "aws_eks_pod_identity_association" "aplicacion" {
  cluster_name    = aws_eks_cluster.laboratorio.name
  namespace       = local.namespace_eks
  service_account = local.cuenta_servicio
  role_arn        = aws_iam_role.pod_eks.arn

  depends_on = [aws_eks_addon.identidad, aws_iam_role_policy.pod_eks]
}
