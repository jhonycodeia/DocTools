Feature -- funcionalidad

karate-config.js archivo configuracion

Scenario: -- caso de prueb

Give Then And When -- gerkin start

Background:
    * url karate.properties['lab.baseUrl']
    * def UUID = Java.type('java.util.UUID')
    * def prefijo = 'karate-' + UUID.randomUUID().toString()
    * def request = read('classpath:request/created.json')

 Examples:
      | operador | valores            |
      | merge    | ['rápida','lenta'] |
      | concat   | ['lenta','rápida'] |
      | race     | ['rápida']         |

<valor> -- uso example
@create_sucessfull -- referencia de escenario
* call read('createnewpets.feature@create_sucessfull) -- llamar otro escenario

print "dwd2" -- imprimir valores
url -- palabra clave de url
path -- palabra clave path
request -- cuerpo peticiones
method -- metodo get, post , patch
status -- codigo 200 ,400
match -- asercion
$.message contains "pep"
#string -- validar tipo 
#number -- validar tipo 
def pet = $.data -- crear variables
response.resultados[0] -- arreglos
* def credencial = "admin:password123"
* def encode = Java.type('java.util.Base64').encoder.encodeToString(credencial.getBytes()) -- ejecutar codigo java
header Ahutorization='Basic '+encoded -- agregar cabezeras


* -- validar
assert -- validar
param --validar
<valor> --validar
Scenario Outline -- validar
Examples: validar

Background: validar


