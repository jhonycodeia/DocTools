Feature: Persistencia reactiva y transacciones

  Background:
    * url karate.properties['lab.baseUrl']
    * def UUID = Java.type('java.util.UUID')
    * def prefijo = 'karate-' + UUID.randomUUID().toString()

  Scenario: Crear, consultar, listar, modificar y borrar un producto
    Given path 'api', 'productos'
    And request { nombre: '#(prefijo)', precio: 12.75 }
    When method post
    Then status 201
    And match response contains { id: '#number', nombre: '#(prefijo)', precio: 12.75 }
    * def id = response.id
    And match header Location == '/api/productos/' + id
    Given path 'api', 'productos', id
    When method get
    Then status 200
    And match response.id == id
    Given path 'api', 'productos'
    When method get
    Then status 200
    And match response[*].id contains id
    Given path 'api', 'productos', id
    And request { nombre: '#(prefijo)', precio: 14.50 }
    When method put
    Then status 200
    And match response.precio == 14.50
    Given path 'api', 'productos', id
    When method delete
    Then status 204
    Given path 'api', 'productos', id
    When method get
    Then status 404

  Scenario: Datos inválidos devuelven 400 y borrar un ID ausente devuelve 404
    Given path 'api', 'productos'
    And request { nombre: ' ', precio: -1 }
    When method post
    Then status 400
    Given path 'api', 'productos', 'lote'
    And request { productos: [null] }
    When method post
    Then status 400
    Given path 'api', 'productos', -1
    When method delete
    Then status 404

  Scenario: Dos inserciones del lote se revierten si falla la última
    * def segundo = prefijo + '-segundo'
    Given path 'api', 'productos', 'lote'
    And request { productos: [{ nombre: '#(prefijo)', precio: 11 }, { nombre: '#(segundo)', precio: 12 }, { nombre: '#(prefijo)', precio: 13 }] }
    When method post
    Then status 409
    And match response.detail == 'El nombre del producto ya existe'
    Given path 'api', 'productos'
    When method get
    Then status 200
    And match response[*].nombre !contains prefijo
    And match response[*].nombre !contains segundo

  Scenario: Un lote válido confirma las dos escrituras y mantiene su orden
    * def segundo = prefijo + '-segundo'
    Given path 'api', 'productos', 'lote'
    And request { productos: [{ nombre: '#(prefijo)', precio: 11 }, { nombre: '#(segundo)', precio: 12 }] }
    When method post
    Then status 201
    And match response == '#[2]'
    And match response[0].nombre == prefijo
    And match response[1].nombre == segundo
    * def primerId = response[0].id
    * def segundoId = response[1].id
    Given path 'api', 'productos', primerId
    When method delete
    Then status 204
    Given path 'api', 'productos', segundoId
    When method delete
    Then status 204
