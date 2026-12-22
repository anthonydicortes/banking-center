Feature: API de cuentas (account-service)

  Background:
    * url accountUrl
    * def datos = call read('classpath:karate/datos.js')
    * def cuenta = { numeroCuenta: '#(datos.numeroCuenta)', tipo: 'Ahorros', saldoInicial: 1000, estado: true, clienteId: 1 }

  Scenario: GET /cuentas lista las cuentas de la semilla
    Given path 'cuentas'
    When method get
    Then status 200
    And match response[*].numeroCuenta contains ['478758', '225487', '495878', '496825']
    And match each response contains { id: '#number', numeroCuenta: '#string', tipo: '#string', saldoInicial: '#number', estado: '#boolean', clienteId: '#number' }

  Scenario: POST /cuentas crea la cuenta, Location y movimiento de saldo inicial
    Given path 'cuentas'
    And request cuenta
    When method post
    Then status 201
    And match response.numeroCuenta == datos.numeroCuenta
    And match response.saldoInicial == 1000
    And match responseHeaders['Location'][0] contains '/cuentas/' + response.id
    * def id = response.id
    Given url accountUrl
    And path 'movimientos'
    When method get
    Then status 200
    * def movs = karate.filter(response, x => x.numeroCuenta == datos.numeroCuenta)
    And match movs == '#[1]'
    And match movs[0] contains { tipo: 'Deposito', valor: 1000, saldo: 1000 }
    Given path 'cuentas', id
    When method delete
    Then status 204

  Scenario: POST /cuentas con saldo inicial 0 no genera movimiento
    * set cuenta.saldoInicial = 0
    Given path 'cuentas'
    And request cuenta
    When method post
    Then status 201
    * def id = response.id
    Given path 'movimientos'
    When method get
    Then status 200
    * def movs = karate.filter(response, x => x.numeroCuenta == datos.numeroCuenta)
    And match movs == '#[0]'
    Given path 'cuentas', id
    When method delete
    Then status 204

  Scenario: POST /cuentas repetido con el mismo número no crea otra (200)
    Given path 'cuentas'
    And request cuenta
    When method post
    Then status 201
    * def id = response.id
    Given path 'cuentas'
    And request cuenta
    When method post
    Then status 200
    And match response.id == id
    Given path 'cuentas', id
    When method delete
    Then status 204

  Scenario Outline: POST /cuentas inválida responde 400 (<caso>)
    * set cuenta.<campo> = <valor>
    Given path 'cuentas'
    And request cuenta
    When method post
    Then status 400
    And match response.error == 'Solicitud inválida'
    And match response.mensaje contains '<campo>'

    Examples:
      | caso                  | campo         | valor       |
      | tipo desconocido      | tipo          | 'Premium'   |
      | saldo negativo        | saldoInicial  | -5          |
      | número con letras     | numeroCuenta  | 'ABC'       |
      | estado nulo           | estado        | null        |
      | cliente nulo          | clienteId     | null        |
      | tres decimales        | saldoInicial  | 10.123      |

  Scenario: GET /cuentas/{id} consulta una cuenta
    Given path 'cuentas'
    And request cuenta
    When method post
    Then status 201
    * def id = response.id
    Given path 'cuentas', id
    When method get
    Then status 200
    And match response.id == id
    And match response.tipo == 'Ahorros'
    Given path 'cuentas', id
    When method delete
    Then status 204

  Scenario: GET /cuentas/{id} inexistente responde 404 con mensaje
    Given path 'cuentas', 999999999
    When method get
    Then status 404
    And match response.error == 'No encontrado'
    And match response.mensaje == 'La cuenta con id 999999999 no existe'

  Scenario: GET /cuentas/{id} con id no numérico responde 400
    Given path 'cuentas', 'abc'
    When method get
    Then status 400
    And match response.mensaje == "El parámetro 'id' tiene un valor inválido"

  Scenario: PUT /cuentas/{id} actualiza la cuenta
    Given path 'cuentas'
    And request cuenta
    When method post
    Then status 201
    * def id = response.id
    * set cuenta.tipo = 'Corriente'
    * set cuenta.estado = false
    Given path 'cuentas', id
    And request cuenta
    When method put
    Then status 200
    And match response contains { tipo: 'Corriente', estado: false }
    Given path 'cuentas', id
    When method delete
    Then status 204

  Scenario: PUT /cuentas/{id} con número de otra cuenta responde 409
    Given path 'cuentas'
    And request cuenta
    When method post
    Then status 201
    * def id = response.id
    * def otra = karate.merge(cuenta, { numeroCuenta: '478758' })
    Given path 'cuentas', id
    And request otra
    When method put
    Then status 409
    And match response.error == 'Conflicto'
    And match response.mensaje == 'Ya existe una cuenta con el mismo número de cuenta'
    Given path 'cuentas', id
    When method delete
    Then status 204

  Scenario: PUT /cuentas/{id} inexistente responde 404
    Given path 'cuentas', 999999999
    And request cuenta
    When method put
    Then status 404
    And match response.mensaje == 'La cuenta con id 999999999 no existe'

  Scenario: DELETE /cuentas/{id} elimina la cuenta y sus movimientos
    Given path 'cuentas'
    And request cuenta
    When method post
    Then status 201
    * def id = response.id
    Given path 'cuentas', id
    When method delete
    Then status 204
    Given path 'cuentas', id
    When method get
    Then status 404
    Given path 'movimientos'
    When method get
    * def movs = karate.filter(response, x => x.numeroCuenta == datos.numeroCuenta)
    Then match movs == '#[0]'

  Scenario: DELETE /cuentas/{id} inexistente responde 404
    Given path 'cuentas', 999999999
    When method delete
    Then status 404
