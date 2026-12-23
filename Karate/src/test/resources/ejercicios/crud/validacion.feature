@crud @validacion
Feature: Cuerpos inválidos y operaciones sobre recursos ausentes

  Background:
    * url baseUrl

  Scenario Outline: Rechazar alta con <campo> inválido
    * def ficha = read('classpath:datos/request/mascotaRequest.json')
    * eval ficha[campo] = valor
    Given path rutaMascotas
    And request ficha
    When method post
    Then status 400
    And match response.campos[campo] == '#string'

    Examples:
      | campo    | valor! |
      | nombre   | ''     |
      | edad     | -1     |
      | adoptada | null   |

  Scenario Outline: <verbo> devuelve 404 para un id inexistente
    Given path rutaMascotas, -1
    And request read('classpath:datos/request/' + archivo)
    When method <verbo>
    Then status 404

    Examples:
      | verbo | archivo               |
      | put   | reemplazoRequest.json |
      | patch | adopcionRequest.json  |

  Scenario: Rechazar JSON malformado
    Given path rutaMascotas
    And header Content-Type = 'application/json'
    And request karate.readAsString('classpath:datos/request/jsonMalformado.txt')
    When method post
    Then status 400
