@dsl @assertions
Feature: Operadores y marcadores de match

  Scenario: Comparar objetos y listas de forma parcial, exacta y profunda
    * def ficha = { id: 2, info: { nombre: 'Luna', edad: 4 }, estados: ['nueva', 'vacunada'] }
    * match ficha != { id: 0 }
    * match ficha !contains { id: 1 }
    * match ficha contains deep { info: { nombre: 'Luna' } }
    * match ficha contains only deep { estados: ['vacunada', 'nueva'], info: { edad: 4, nombre: 'Luna' }, id: 2 }
    * match ficha.estados contains ['vacunada']
    * match ficha.estados contains any ['vacunada', 'en revisión']
    * match ficha.estados contains only ['vacunada', 'nueva']
    * def fichas = ([ficha])
    * match each fichas contains deep { info: { edad: '#number' } }

  Scenario: Validar tipos, ausencia, predicados, esquemas y referencias
    * def estado = { nombre: 'Luna', edad: 4, adoptada: false, alias: null, etiquetas: ['gato', 'esterilizada'] }
    * match estado == { nombre: '#regex [A-Z][a-z]+', edad: '#number? _ >= 0', adoptada: '#boolean', alias: '#null', etiquetas: '#[2] #string', nota: '##string' }
    * match estado.edad == '#notnull'
    * match estado.nombre == '#present'
    * match estado.id == '#notpresent'
    * match estado.etiquetas == '#array'
    * match estado == '#object'
    * match estado.alias == '#ignore'
    * def item = { nombre: '#string', edad: '#number' }
    * match [{ nombre: 'Pipa', edad: 9 }] == '#[] item'
    * match each [{ edad: 5, minima: 2 }] contains { edad: '#? _ >= _$.minima' }
    * match { min: 2, max: 4 } contains { max: '#? _ > $.min' }

  Scenario: Examinar el resultado devuelto por karate.match sin lanzar una aserción
    * def resultado = karate.match({ a: 1 }, { a: 1 })
    * match resultado.pass == true
    * assert resultado.pass
