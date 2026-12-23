import json


TIPOS_VALIDOS = {"PRODUCTO_CREADO", "PRODUCTO_ACTUALIZADO"}


def handler(event, context):
    """Informa qué registros deben reintentarse y registra los procesados."""
    fallos = []
    for registro in event["Records"]:
        mensaje_id = registro["messageId"]
        try:
            evento = json.loads(registro["body"])
            validar(evento)
            print(json.dumps({
                "estado": "procesado",
                "mensajeId": mensaje_id,
                "eventoId": evento["eventoId"],
                "tipo": evento["tipo"],
            }))
        except (ValueError, TypeError):
            print(json.dumps({"estado": "evento_invalido", "mensajeId": mensaje_id}))
            fallos.append({"itemIdentifier": mensaje_id})
    return {"batchItemFailures": fallos}


def validar(evento):
    if not isinstance(evento, dict):
        raise ValueError("El evento debe ser un objeto JSON")
    tipo = evento.get("tipo")
    evento_id = evento.get("eventoId")
    referencia = evento.get("referencia")
    if (
        not isinstance(tipo, str) or tipo not in TIPOS_VALIDOS
        or not isinstance(evento_id, str) or not evento_id.strip()
        or not isinstance(referencia, str) or not referencia.strip() or len(referencia) > 100
    ):
        raise ValueError("Tipo, identificador o referencia inválidos")
