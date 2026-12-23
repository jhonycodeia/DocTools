Feature: Pasos reutilizables del CRUD

  Background:
    * url baseUrl

  @name=crear @create_sucessfull
  Scenario: Crear mascota y entregar el id para los siguientes pasos
    * def UUID = Java.type('java.util.UUID')
    * def prefijo = 'karate-' + UUID.randomUUID().toString()
    * def especieEsperada = karate.get('especie', 'GATO')
    * def nombreUnico = karate.get('nombre', prefijo)
    * def ficha = read('classpath:datos/request/mascotaRequest.json')
    * set ficha.nombre = nombreUnico
    * set ficha.especie = especieEsperada
    * set ficha.edad = karate.get('edad', 2)
    Given path rutaMascotas
    And request ficha
    When method post
    Then status 201
    And match response contains ficha
    And match response == read('classpath:datos/response/mascotaResponse.json')
    * def ubicacion = '/api/mascotas/' + response.id
    And match header Location == ubicacion
    * def mascota = response
    * def mascotaId = mascota.id

  @name=consultar
  Scenario: Consultar una mascota creada por otro feature
    Given path rutaMascotas, mascotaId
    When method get
    Then status 200
    * def mascotaConsultada = response

  @name=borrar
  Scenario: Retirar la mascota creada por el escenario llamador
    Given path rutaMascotas, mascotaId
    When method delete
    Then status 204
