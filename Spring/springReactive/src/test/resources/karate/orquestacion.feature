Feature: Orquestación concurrente y recuperación con WebClient

  Background:
    * url karate.properties['lab.baseUrl']

  Scenario Outline: Operaciones sanas en los tres modos
    Given path 'api', 'orquestacion', '<modo>'
    When method get
    Then status 200
    And match response.estado == 'completo'
    And match response.resultados[*].valor == [12, 42]

    Examples:
      | modo     |
      | estricto |
      | parcial  |
      | esperar  |

  Scenario Outline: Fallo de inventario en las tres estrategias
    Given path 'api', 'orquestacion', '<modo>'
    And param fallaInventario = true
    When method get
    Then status <codigo>
    And match response.estado == '<estado>'
    And match response.resultados[0] contains { servicio: 'inventario', ok: false }

    Examples:
      | modo     | codigo | estado        |
      | estricto | 503    | no_disponible |
      | parcial  | 200    | parcial       |
      | esperar  | 503    | no_disponible |

  Scenario: Errores múltiples y recuperación parcial
    Given path 'api', 'orquestacion', 'esperar'
    And params { fallaInventario: true, fallaPrecio: true }
    When method get
    Then status 503
    And match response.resultados[0].servicio == 'inventario y precio'
    Given path 'api', 'orquestacion', 'parcial'
    And param fallaPrecio = true
    When method get
    Then status 200
    And match response.resultados[0] contains { servicio: 'inventario', valor: 12, ok: true }
    And match response.resultados[1] contains { servicio: 'precio', ok: false }

  Scenario: La dependencia devuelve un estado de error y Actuator expone métricas
    Given path 'api', 'dependencias', 'precio'
    And param falla = true
    When method get
    Then status 503
    Given path 'api', 'observabilidad', 'operacion'
    And param fallback = true
    When method get
    Then status 200
    And match response == { resultado: 'fallback' }
    Given path 'api', 'observabilidad', 'operacion'
    When method get
    Then status 200
    And match response == { resultado: 'ok' }
    Given path 'actuator', 'metrics', 'lab.operacion.resultados'
    And param tag = 'resultado:fallback'
    When method get
    Then status 200
    And match response.name == 'lab.operacion.resultados'
    And assert response.measurements[0].value >= 1
