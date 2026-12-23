Feature: Doble del servicio externo de la clínica

  Background:
    * def consultas = 0
    * def plantillas = read('classpath:datos/response/clinicaMockResponses.json')

  Scenario: pathMatches('/clinica/estado') && methodIs('get')
    * def consultas = consultas + 1
    * copy response = plantillas.estado
    * set response.lista = consultas >= 2
    * set response.consultas = consultas

  Scenario: pathMatches('/clinica/mascotas/{id}') && methodIs('get')
    * copy response = plantillas.turno
    * set response.id = pathParams.id
    * def responseHeaders = { 'X-Origen': 'clinica-mock' }

  Scenario: pathMatches('/clinica/registro') && methodIs('post')
    * def responseStatus = 202
    * copy response = plantillas.registro
    * set response.nombre = request.nombre

  Scenario: pathMatches('/clinica/credencial') && methodIs('get')
    * copy response = plantillas.credencial
    * set response.esquema = headerContains('Authorization', 'Basic ')

  Scenario:
    * def responseStatus = 404
    * def response = plantillas.rutaAusente
