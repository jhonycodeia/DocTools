Feature: Invocación sin selectores desde Runner.runFeature

  Scenario: Delegar en el escenario etiquetado que construye la etiqueta
    * call read('classpath:soporte/semilla.feature@name=etiqueta')
