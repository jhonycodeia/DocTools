@crud
Feature: Crear, reemplazar, modificar y eliminar una mascota

  Background:
    * url baseUrl

  Scenario: Ciclo completo con PUT idempotente y PATCH parcial
    * def alta = call read('classpath:soporte/mascotas.feature@name=crear')
    * match alta.mascotaId == '#number'
    * def reemplazo = read('classpath:datos/request/reemplazoRequest.json')
    Given path rutaMascotas, alta.mascotaId
    And request reemplazo
    When method put
    Then status 200
    And match response == karate.merge(reemplazo, { id: alta.mascotaId })
    * def primera = response
    Given path rutaMascotas, alta.mascotaId
    And request reemplazo
    When method put
    Then status 200
    And match response == primera
    Given path rutaMascotas, alta.mascotaId
    And request read('classpath:datos/request/adopcionRequest.json')
    When method patch
    Then status 200
    And match response == karate.merge(primera, { adoptada: true })
    * def comprobacion = call read('classpath:soporte/mascotas.feature@name=consultar') alta
    * match comprobacion.mascotaConsultada == response
    * def baja = call read('classpath:soporte/mascotas.feature@name=borrar') alta
    Given path rutaMascotas, alta.mascotaId
    When method get
    Then status 404
    Given path rutaMascotas, alta.mascotaId
    When method delete
    Then status 404

  Scenario: Un PATCH inválido conserva el recurso
    * def alta = call read('classpath:soporte/mascotas.feature@name=crear')
    Given path rutaMascotas, alta.mascotaId
    And request read('classpath:datos/request/cambioInvalidoRequest.json')
    When method patch
    Then status 400
    And match response.detail contains 'edad'
    * def comprobacion = call read('classpath:soporte/mascotas.feature@name=consultar') alta
    * match comprobacion.mascotaConsultada == alta.mascota
    * def baja = call read('classpath:soporte/mascotas.feature@name=borrar') alta
