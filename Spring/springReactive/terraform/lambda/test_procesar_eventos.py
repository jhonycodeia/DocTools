import io
import json
import unittest
from contextlib import redirect_stdout

from procesar_eventos import handler


class ProcesarEventosTest(unittest.TestCase):
    def test_lote_mixto_reintenta_solo_los_invalidos(self):
        bueno = {"eventoId": "evento-1", "tipo": "PRODUCTO_CREADO", "referencia": "producto-1"}
        lote = {"Records": [
            {"messageId": "ok", "body": json.dumps(bueno)},
            {"messageId": "formato", "body": "invalido"},
            {"messageId": "sin-campos", "body": "{}"},
        ]}
        with redirect_stdout(io.StringIO()) as registro:
            resultado = handler(lote, None)
        self.assertEqual(resultado["batchItemFailures"], [
            {"itemIdentifier": "formato"}, {"itemIdentifier": "sin-campos"},
        ])
        lineas = [json.loads(linea) for linea in registro.getvalue().splitlines()]
        self.assertEqual(lineas[0]["eventoId"], "evento-1")
        self.assertEqual(lineas[0]["estado"], "procesado")
        self.assertEqual(len(lineas), 3)

    def test_lote_vacio(self):
        self.assertEqual(handler({"Records": []}, None), {"batchItemFailures": []})


if __name__ == "__main__":
    unittest.main()
