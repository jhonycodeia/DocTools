@manual @ui
Feature: Navegador y selectores sobre un documento local

  Scenario: Completar y verificar la ficha
    * def html = karate.readAsString('classpath:soporte/clinica-browser.html')
    * def Base64 = Java.type('java.util.Base64')
    * def pagina = 'data:text/html;charset=utf-8;base64,' + Base64.getEncoder().encodeToString(html.getBytes())
    * def opciones = { type: 'chrome', headless: true }
    * def ejecutable = karate.properties['lab.chrome']
    * if (ejecutable) opciones.executable = ejecutable
    * if (karate.properties['lab.chromeLog'] == 'true') opciones.showDriverLog = true
    * configure driver = opciones
    Given driver pagina
    And waitFor('#nombre')
    When input('#nombre', 'Luna')
    And click('button[type=submit]')
    Then waitForText('#resultado', 'Mascota: Luna')
    And match text('h1') == 'Ficha de mascota'
    * screenshot()
