@http @formatos
Feature: Cabeceras, cookies y cuerpos de petición

  Background:
    * url baseUrl
    * configure headers = { 'X-Lab-Cliente': '#(clienteLab)' }

  Scenario: Query URL-encoded, cabeceras y cookies
    Given path 'ejercicios', 'http', 'eco'
    And param etiqueta = 'gato & ave'
    And header X-Ejercicio = 'cabeceras'
    And headers { Accept: 'application/json' }
    And cookie modo = 'demo'
    And cookies { tema: 'claro' }
    When method get
    Then status 200
    * def ecoEsperado = read('classpath:datos/response/ecoResponse.json')
    * set ecoEsperado.cliente = clienteLab
    And match response == ecoEsperado
    And match responseCookies.visita.value == 'confirmada'
    And match header Set-Cookie contains 'HttpOnly'
    * print 'Tiempo HTTP en ms', responseTime

  Scenario: Formulario URL-encoded
    Given path 'ejercicios', 'http', 'formulario'
    And form field mascota = 'Michi'
    And form fields { raza: 'mestiza', color: 'gris' }
    When method post
    Then status 200
    And match response == read('classpath:datos/response/formularioResponse.json')

  Scenario: Multipart con dos archivos y dos campos
    Given path 'ejercicios', 'http', 'archivo'
    And multipart field titulo = 'Ficha'
    And multipart fields { tipo: 'adopcion' }
    And multipart file archivo = { read: 'classpath:datos/nota.txt', filename: 'ficha.txt', contentType: 'text/plain' }
    And multipart files { anexo: { value: 'abc', filename: 'anexo.txt', contentType: 'text/plain' } }
    When method post
    Then status 200
    And match response == read('classpath:datos/response/archivoResponse.json')

  Scenario: SOAP 1.1 y aserciones XPath
    Given path 'ejercicios', 'http', 'xml'
    And request read('classpath:datos/request/consultaSoapRequest.xml')
    When soap action 'urn:consultaMascota'
    Then status 200
    And match response /Envelope/Body/consulta/mascota == 'Luna'
    And match header X-Soap-Action contains 'urn:consultaMascota'

  Scenario: Multipart con una parte descrita por un objeto externo
    Given path 'ejercicios', 'http', 'archivo'
    And multipart fields { titulo: 'Ficha', tipo: 'adopcion' }
    And multipart entity read('classpath:datos/request/parteMultipartRequest.json')
    When method post
    Then status 200
    And match response == read('classpath:datos/response/parteMultipartResponse.json')
