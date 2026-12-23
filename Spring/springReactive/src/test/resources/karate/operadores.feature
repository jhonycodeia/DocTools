Feature: Operadores y señales de Reactor vía HTTP

  Background:
    * url karate.properties['lab.baseUrl']

  Scenario Outline: Fuentes de Mono que emiten valor
    Given path 'api', 'fuentes', 'mono', '<fuente>'
    When method get
    Then status 200
    And match response == '<valor>'

    Examples:
      | fuente        | valor                       |
      | just          | valor inmediato             |
      | just-or-empty | valor opcional               |
      | defer         | evaluado al suscribirse      |
      | supplier      | producido por el supplier    |
      | never         | sin señal dentro del plazo   |

  Scenario: Mono vacío completa y Mono error devuelve un problema HTTP
    Given path 'api', 'fuentes', 'mono', 'empty'
    When method get
    Then status 200
    And assert !response
    Given path 'api', 'fuentes', 'mono', 'error'
    When method get
    Then status 422
    And match response.status == 422

  Scenario Outline: Fuentes de Flux
    Given path 'api', 'fuentes', 'flux', '<fuente>'
    When method get
    Then status 200
    And match response == <valores>

    Examples:
      | fuente   | valores    |
      | just     | [10,20,30] |
      | iterable | [1,2,3]    |
      | range    | [1,2,3,4]  |
      | generate | [1,2,3]    |

  Scenario: Reevaluación y cache
    Given path 'api', 'fuentes', 'suscripciones'
    When method get
    Then status 200
    And match response == { just: [1,1], diferido: [2,3], cache: [4,4] }

  Scenario Outline: Orden de tareas con demoras diferentes
    Given path 'api', 'orden', '<operador>'
    When method get
    Then status 200
    And match response == <valores>

    Examples:
      | operador            | valores     |
      | flat-map            | [3,2,1]     |
      | flat-map-sequential | [1,2,3]     |
      | concat-map          | [1,2,3]     |

  Scenario: Zip en Mono y Flux
    Given path 'api', 'combinaciones', 'zip'
    When method get
    Then status 200
    And match response == { nombre: 'cuaderno', numero: 42 }
    Given path 'api', 'combinaciones', 'zip'
    And param vacio = true
    When method get
    Then status 200
    And assert !response
    Given path 'api', 'combinaciones', 'zip-flux'
    When method get
    Then status 200
    And match response == [{ nombre: 'a', numero: 1 }, { nombre: 'b', numero: 2 }]

  Scenario Outline: Combinar publicaciones
    Given path 'api', 'combinaciones', '<operador>'
    When method get
    Then status 200
    And match response == <valores>

    Examples:
      | operador | valores            |
      | merge    | ['rápida','lenta'] |
      | concat   | ['lenta','rápida'] |
      | race     | ['rápida']         |

  Scenario Outline: Respuestas alternativas y retry
    Given path 'api', 'resiliencia', 'fallback'
    And param caso = '<caso>'
    When method get
    Then status 200
    And match response == '<valor>'

    Examples:
      | caso    | valor                   |
      | ok      | principal               |
      | vacio   | alternativa por vacío   |
      | error   | alternativa por error   |
      | timeout | alternativa por tiempo  |

  Scenario: Retry agotado y recuperación en el tercer intento
    Given path 'api', 'resiliencia', 'retry'
    And param fallos = 2
    When method get
    Then status 200
    And match response == { numero: 3, resultado: 'ok' }
    Given path 'api', 'resiliencia', 'retry'
    And param fallos = 3
    When method get
    Then status 503
    And match response.status == 503

  Scenario: Lotes, contexto, SSE y ruta funcional
    Given path 'api', 'flujos', 'lotes'
    When method get
    Then status 200
    And match response == [[20,40],[60,80],[100]]
    Given path 'api', 'flujos', 'contexto'
    And header X-Lab-Id = 'escenario-http'
    When method get
    Then status 200
    And match response == { id: 'escenario-http' }
    Given path 'api', 'flujos', 'sse'
    And header Accept = 'text/event-stream'
    When method get
    Then status 200
    And match header Content-Type contains 'text/event-stream'
    And match response contains 'data:4'
    Given path 'api', 'funcional', 'saludo'
    And param nombre = 'Marta'
    When method get
    Then status 200
    And match response == { mensaje: 'Hola, Marta' }
