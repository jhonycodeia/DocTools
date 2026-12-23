@http
Feature: Métodos HTTP de lectura y negociación

  Background:
    * url baseUrl

  Scenario: HEAD conserva Content-Type y omite el cuerpo de GET
    * def alta = call read('classpath:soporte/mascotas.feature@name=crear')
    * match alta.mascotaId == '#number'
    Given path rutaMascotas, alta.mascotaId
    When method head
    Then status 200
    And match header Content-Type contains 'application/json'
    And assert responseBytes == null || responseBytes.length == 0
    * def baja = call read('classpath:soporte/mascotas.feature@name=borrar') alta

  Scenario: OPTIONS anuncia métodos de la colección y del recurso
    Given path rutaMascotas
    When method options
    Then status 200
    * def permitidos = responseHeaders['Allow'][0].split(',').map(x => x.trim())
    * match permitidos contains only ['GET', 'HEAD', 'POST', 'OPTIONS']
    Given path rutaMascotas, 1
    When method options
    Then status 200
    * def permitidos = responseHeaders['Allow'][0].split(',').map(x => x.trim())
    * match permitidos contains only ['GET', 'HEAD', 'PUT', 'PATCH', 'DELETE', 'OPTIONS']

  Scenario: TRACE está deshabilitado en el servidor REST
    Given path rutaMascotas
    When method trace
    Then status 405

  Scenario: CONNECT no establece un túnel en el servidor REST
    * def Cliente = Java.type('dev.mascotas.karate.soporte.HttpDeLaboratorio')
    * def estado = Cliente.estadoConnect(Cliente.puerto(baseUrl))
    * match [400, 405, 501] contains estado

  Scenario: POST sobre un recurso individual es 405
    Given path rutaMascotas, 1
    When method post
    Then status 405
    And match header Allow contains 'PATCH'
