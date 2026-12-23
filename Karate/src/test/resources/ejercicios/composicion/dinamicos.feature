@datos @composicion
Feature: Escenarios dinámicos y llamadas encadenadas por @name

  Background:
    * def catalogo = callonce read('classpath:soporte/semilla.feature@name=catalogo')
    * def reutilizado = karate.callSingle('classpath:soporte/semilla.feature@name=catalogo')

  @setup=lotes
  Scenario: Cargar filas CSV para el outline
    * def registros = read('classpath:datos/lotes.csv')
    * def filas = karate.map(registros, fila => ({ especie: fila.especie, edad: Number(fila.edad) }))

  Scenario Outline: Alta y consulta dinámicas para <especie>
    * match catalogo.especies contains especie
    * match reutilizado.claveCache == 'catalogo-mascotas'
    * def alta = call read('classpath:soporte/mascotas.feature@name=crear') __row
    * match alta.mascotaId == '#number'
    * def consulta = call read('classpath:soporte/mascotas.feature@name=consultar') alta
    * match consulta.mascotaConsultada == alta.mascota
    * match consulta.mascotaConsultada.edad == edad
    * def baja = call read('classpath:soporte/mascotas.feature@name=borrar') alta

    Examples:
      | karate.setup('lotes').filas |

  Scenario: Ejecutar un feature por cada elemento y conservar todas las salidas
    * table entradas
      | especie | edad |
      | 'GATO'  | 2    |
      | 'PERRO' | 8    |
    * def altas = call read('classpath:soporte/mascotas.feature@name=crear') entradas
    * match altas == '#[2]'
    * match each altas contains { mascotaId: '#number', mascota: '#object' }
    * match karate.map(altas, dato => dato.mascota.especie) == ['GATO', 'PERRO']
    * def bajas = call read('classpath:soporte/mascotas.feature@name=borrar') altas

  Scenario: Compartir alcance en una llamada sin asignación
    * def nombre = 'Pipa'
    * call read('classpath:soporte/semilla.feature@name=etiqueta')
    * match etiqueta == 'mascota-Pipa'

  Scenario Outline: Tabla del apunte para <operador>
    * def operadores = read('classpath:datos/operadores.json')
    * match operadores[operador] == valores
    * match __num == '#number'

    Examples:
      | operador | valores!           |
      | merge    | ['rápida','lenta']  |
      | concat   | ['lenta','rápida']  |
      | race     | ['rápida']          |
