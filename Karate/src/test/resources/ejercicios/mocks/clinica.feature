@mock
Feature: Dobles de prueba, reintentos y cliente JavaScript

  Background:
    * def servidor = karate.start('classpath:soporte/clinica-mock.feature')
    * url servidor.url

  Scenario: Hacer polling hasta que la clínica esté lista
    * configure retry = { count: 4, interval: 60 }
    Given path 'clinica', 'estado'
    And retry until responseStatus == 200 && response.lista
    When method get
    Then status 200
    And match response == read('classpath:datos/response/clinicaListaResponse.json')

  Scenario: Consultar un turno y registrar una mascota en el mock
    Given path 'clinica', 'mascotas', 9
    When method get
    Then status 200
    And match header X-Origen == 'clinica-mock'
    And match response == read('classpath:datos/response/turnoResponse.json')
    Given path 'clinica', 'registro'
    And request read('classpath:datos/request/registroRequest.json')
    When method post
    Then status 202
    And match response == read('classpath:datos/response/registroResponse.json')

  Scenario: Enviar una cabecera Basic con una muestra inventada
    * def Base64 = Java.type('java.util.Base64')
    * def muestra = 'demo:ejemplo'
    * def token = Base64.getEncoder().encodeToString(muestra.getBytes())
    Given path 'clinica', 'credencial'
    And header Authorization = 'Basic ' + token
    When method get
    Then status 200
    And match response.esquema == true
