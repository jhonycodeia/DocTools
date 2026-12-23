@crud
Feature: Consultar el catálogo y filtrar mascotas

  Background:
    * url baseUrl

  @smoke
  Scenario: Consultar el catálogo de mascotas
    Given path rutaMascotas
    When method get
    Then status 200
    And match header Content-Type contains 'application/json'
    And match response == '#array'

  Scenario: Buscar por tres parámetros y leer la primera coincidencia
    * def alta = call read('classpath:soporte/mascotas.feature@name=crear') { especie: 'AVE' }
    Given path rutaMascotas
    And param nombre = alta.nombreUnico
    And params { especie: 'AVE', adoptada: false }
    When method get
    Then status 200
    And match response == '#[1]'
    And match response[0] == alta.mascota
    And match $[0].especie == 'AVE'
    But match $[0].adoptada != true
    And assert responseTime >= 0
    * def baja = call read('classpath:soporte/mascotas.feature@name=borrar') alta

  Scenario: Una mascota ausente devuelve un problema HTTP
    Given path rutaMascotas, -1
    When method get
    Then status 404
    And match header Content-Type contains 'application/problem+json'
    And match response contains read('classpath:datos/response/mascotaAusenteResponse.json')
    And match $.detail contains 'no encontrada'
