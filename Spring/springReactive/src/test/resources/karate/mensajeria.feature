Feature: Contrato REST de publicación asíncrona

  Background:
    * url karate.properties['lab.baseUrl']

  Scenario: Responde 202 con el ID de la cola y del evento
    Given path 'api', 'mensajeria', 'eventos'
    And request { tipo: 'PRODUCTO_CREADO', referencia: 'p-21' }
    When method post
    Then status 202
    And match response == { eventoId: '#uuid', mensajeId: 'sqs-prueba' }

  Scenario: Un evento sin referencia devuelve 400
    Given path 'api', 'mensajeria', 'eventos'
    And request { tipo: 'PRODUCTO_CREADO', referencia: ' ' }
    When method post
    Then status 400
