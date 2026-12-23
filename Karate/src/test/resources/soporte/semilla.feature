Feature: Utilidades sin peticiones HTTP

  @name=catalogo
  Scenario: Preparar datos compartidos sin estado mutable
    * def especies = ['PERRO', 'GATO', 'AVE', 'OTRA']
    * def claveCache = 'catalogo-mascotas'

  @name=etiqueta
  Scenario: Construir una etiqueta a partir de un argumento Java o Karate
    * def etiqueta = 'mascota-' + nombre
