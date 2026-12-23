@dsl
Feature: Tipos, transformación de datos y JavaScript

  Scenario: Crear, copiar, obtener y modificar documentos JSON
    * def nombre = 'Luna'
    * def datoOpcional = null
    * def original = { nombre: '#(nombre)', nota: '##(datoOpcional)', temporal: true, etiquetas: ['adopcion', 'joven'] }
    * copy ficha = original
    * set ficha.nombre = 'Nube'
    * set ficha.etiquetas[1] = 'adulta'
    * set ficha
      | path    | value    |
      | especie | 'GATO'   |
      | edad    | 5        |
    * remove ficha.temporal
    * def seleccion = get ficha $.etiquetas[1]
    * match seleccion == 'adulta'
    * match original.nombre == 'Luna'
    * match original.nota == '#notpresent'
    * match ficha == { nombre: 'Nube', especie: 'GATO', edad: 5, etiquetas: ['adopcion', 'adulta'] }

  Scenario: Convertir texto, YAML, CSV, XML y JSON
    * text plantilla =
      """
      {"nombre":"{nombre}","especie":"{tipo}"}
      """
    * replace plantilla
      | token    | value  |
      | {nombre} | 'Nube' |
      | {tipo}   | 'GATO' |
    * json ficha = plantilla
    * string otraVez = ficha
    * match otraVez contains 'Nube'
    * yaml opciones =
      """
      entorno: prueba
      especies:
        - GATO
        - PERRO
      """
    * csv filas =
      """
      nombre,especie
      Nube,GATO
      Rayo,PERRO
      """
    * match opciones.especies == karate.map(filas, x => x.especie)
    * def nombreXml = ficha.nombre
    * xml documento = <ficha><nombre>#(nombreXml)</nombre><edad>3</edad></ficha>
    * set documento /ficha/edad = '4'
    * match documento /ficha/edad == '4'
    * xmlstring xmlPlano = documento
    * match xmlPlano contains '<edad>4</edad>'
    * def binario = karate.toBytes([78, 117, 98, 101])
    * match binario.length == 4

  @interop
  Scenario: Java y flujo condicional dentro de pasos Karate
    * def JavaBase64 = Java.type('java.util.Base64')
    * def muestra = 'demo:ejemplo'
    * def codificada = JavaBase64.getEncoder().encodeToString(muestra.getBytes())
    * match codificada == 'ZGVtbzplamVtcGxv'
    * def descripcion = 'pendiente'
    * if (codificada.length > 0) karate.set('descripcion', 'codificada')
    * eval karate.set('longitud', muestra.length)
    * assert longitud == 12
    * match descripcion == 'codificada'
    * def funcion = function(item) { return item.especie.toLowerCase() + ':' + item.nombre; }
    * match funcion({ especie: 'AVE', nombre: 'Pico' }) == 'ave:Pico'

  Scenario: Usar utilidades de colecciones y JsonPath
    * def filas = [{ id: 1, especie: 'AVE' }, { id: 2, especie: 'GATO' }]
    * def ids = karate.jsonPath(filas, '$[*].id')
    * match ids == [1, 2]
    * def aves = karate.filter(filas, x => x.especie == 'AVE')
    * match karate.sizeOf(aves) == 1
    * match karate.keysOf(aves[0]) contains only ['id', 'especie']
    * match karate.urlDecode(karate.urlEncode('Río & Sol')) == 'Río & Sol'
    * match karate.typeOf(filas) == 'list'
    * match karate.uuid() == '#uuid'

  Scenario: Adjuntar evidencia y documentación en el reporte
    * def resultado = 'Ficha de mascota comprobada'
    * doc 'classpath:datos/resumen.html'
    * eval karate.embed(resultado, 'text/plain')
    * match resultado contains 'mascota'
