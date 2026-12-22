Feature: API de movimientos (account-service)

  Background:
    * url accountUrl
    * def datos = call read('classpath:karate/datos.js')
    * def cuenta = { numeroCuenta: '#(datos.numeroCuenta)', tipo: 'Ahorros', saldoInicial: 1000, estado: true, clienteId: 1 }
    * def crearCuenta = function(c) { return karate.call('classpath:karate/crear-cuenta.feature', { cuenta: c }).id }

  Scenario: POST /movimientos retiro descuenta el saldo y devuelve Location
    * def id = crearCuenta(cuenta)
    Given path 'movimientos'
    And header Idempotency-Key = datos.clave
    And request { numeroCuenta: '#(datos.numeroCuenta)', valor: -575 }
    When method post
    Then status 201
    And match response contains { tipo: 'Retiro', valor: -575, saldo: 425, numeroCuenta: '#(datos.numeroCuenta)' }
    And match responseHeaders['Location'][0] contains '/movimientos/' + response.id
    * call read('classpath:karate/eliminar-cuenta.feature') { id: '#(id)' }

  Scenario: POST /movimientos depósito suma al saldo
    * def id = crearCuenta(cuenta)
    Given path 'movimientos'
    And header Idempotency-Key = datos.clave
    And request { numeroCuenta: '#(datos.numeroCuenta)', valor: 600 }
    When method post
    Then status 201
    And match response contains { tipo: 'Deposito', valor: 600, saldo: 1600 }
    * call read('classpath:karate/eliminar-cuenta.feature') { id: '#(id)' }

  Scenario: POST /movimientos sin movimientos previos usa el saldo inicial (cuenta en 0)
    * set cuenta.saldoInicial = 0
    * def id = crearCuenta(cuenta)
    Given path 'movimientos'
    And header Idempotency-Key = datos.clave
    And request { numeroCuenta: '#(datos.numeroCuenta)', valor: 150 }
    When method post
    Then status 201
    And match response contains { tipo: 'Deposito', saldo: 150 }
    * call read('classpath:karate/eliminar-cuenta.feature') { id: '#(id)' }

  Scenario: POST /movimientos retiro que deja saldo en 0 es válido
    * def id = crearCuenta(cuenta)
    Given path 'movimientos'
    And header Idempotency-Key = datos.clave
    And request { numeroCuenta: '#(datos.numeroCuenta)', valor: -1000 }
    When method post
    Then status 201
    And match response.saldo == 0
    * call read('classpath:karate/eliminar-cuenta.feature') { id: '#(id)' }

  Scenario: POST /movimientos sin saldo suficiente responde 422 Saldo no disponible
    * def id = crearCuenta(cuenta)
    Given path 'movimientos'
    And header Idempotency-Key = datos.clave
    And request { numeroCuenta: '#(datos.numeroCuenta)', valor: -1000.01 }
    When method post
    Then status 422
    And match response.error == 'Regla de negocio'
    And match response.mensaje == 'Saldo no disponible'
    Given path 'movimientos'
    When method get
    * def movs = karate.filter(response, x => x.numeroCuenta == datos.numeroCuenta)
    Then match movs == '#[1]'
    * call read('classpath:karate/eliminar-cuenta.feature') { id: '#(id)' }

  Scenario: POST /movimientos con la misma clave devuelve el mismo movimiento (200) sin duplicar
    * def id = crearCuenta(cuenta)
    Given path 'movimientos'
    And header Idempotency-Key = datos.clave
    And request { numeroCuenta: '#(datos.numeroCuenta)', valor: -100 }
    When method post
    Then status 201
    * def movimientoId = response.id
    Given path 'movimientos'
    And header Idempotency-Key = datos.clave
    And request { numeroCuenta: '#(datos.numeroCuenta)', valor: -100 }
    When method post
    Then status 200
    And match response.id == movimientoId
    And match response.saldo == 900
    Given path 'movimientos'
    When method get
    * def movs = karate.filter(response, x => x.numeroCuenta == datos.numeroCuenta)
    Then match movs == '#[2]'
    * call read('classpath:karate/eliminar-cuenta.feature') { id: '#(id)' }

  Scenario: POST /movimientos con una clave de otra cuenta responde 409
    * def id = crearCuenta(cuenta)
    Given path 'movimientos'
    And header Idempotency-Key = datos.clave
    And request { numeroCuenta: '#(datos.numeroCuenta)', valor: -10 }
    When method post
    Then status 201
    Given path 'movimientos'
    And header Idempotency-Key = datos.clave
    And request { numeroCuenta: '478758', valor: -10 }
    When method post
    Then status 409
    And match response.error == 'Conflicto'
    * call read('classpath:karate/eliminar-cuenta.feature') { id: '#(id)' }

  Scenario: POST /movimientos sin encabezado Idempotency-Key responde 400
    Given path 'movimientos'
    And request { numeroCuenta: '478758', valor: -10 }
    When method post
    Then status 400
    And match response.mensaje == "Falta el encabezado 'Idempotency-Key'"

  Scenario: POST /movimientos con Idempotency-Key que no es UUID responde 400
    Given path 'movimientos'
    And header Idempotency-Key = 'no-es-uuid'
    And request { numeroCuenta: '478758', valor: -10 }
    When method post
    Then status 400
    And match response.error == 'Solicitud inválida'

  Scenario: POST /movimientos con cuenta inexistente responde 404
    Given path 'movimientos'
    And header Idempotency-Key = datos.clave
    And request { numeroCuenta: '999999999', valor: 10 }
    When method post
    Then status 404
    And match response.mensaje == 'La cuenta con número 999999999 no existe'

  Scenario Outline: POST /movimientos inválido responde 400 (<caso>)
    Given path 'movimientos'
    And header Idempotency-Key = datos.clave
    And request <cuerpo>
    When method post
    Then status 400
    And match response.error == 'Solicitud inválida'

    Examples:
      | caso              | cuerpo                                      |
      | valor cero        | { numeroCuenta: '478758', valor: 0 }        |
      | valor nulo        | { numeroCuenta: '478758' }                  |
      | cuenta vacía      | { numeroCuenta: '', valor: 10 }             |

  Scenario: GET /movimientos lista los movimientos con su cuenta
    Given path 'movimientos'
    When method get
    Then status 200
    And match each response contains { id: '#number', numeroCuenta: '#string', tipo: '#string', valor: '#number', saldo: '#number', fecha: '#string' }
    And match response[*].numeroCuenta contains '478758'

  Scenario: GET /movimientos/{id} consulta un movimiento
    * def id = crearCuenta(cuenta)
    Given path 'movimientos'
    And header Idempotency-Key = datos.clave
    And request { numeroCuenta: '#(datos.numeroCuenta)', valor: 50 }
    When method post
    Then status 201
    * def movimientoId = response.id
    Given path 'movimientos', movimientoId
    When method get
    Then status 200
    And match response contains { id: '#(movimientoId)', tipo: 'Deposito', valor: 50, saldo: 1050 }
    * call read('classpath:karate/eliminar-cuenta.feature') { id: '#(id)' }

  Scenario: GET /movimientos/{id} inexistente responde 404
    Given path 'movimientos', 999999999
    When method get
    Then status 404
    And match response.mensaje == 'El movimiento con id 999999999 no existe'

  Scenario: GET /movimientos/{id} con id no numérico responde 400
    Given path 'movimientos', 'abc'
    When method get
    Then status 400
    And match response.mensaje == "El parámetro 'id' tiene un valor inválido"

  Scenario: PUT /movimientos/{id} corrige por reverso y una segunda corrección responde 409
    * def id = crearCuenta(cuenta)
    Given path 'movimientos'
    And header Idempotency-Key = datos.clave
    And request { numeroCuenta: '#(datos.numeroCuenta)', valor: -575 }
    When method post
    Then status 201
    * def original = response.id
    Given path 'movimientos', original
    And header Idempotency-Key = java.util.UUID.randomUUID() + ''
    And request { valor: -500 }
    When method put
    Then status 200
    And match response contains { tipo: 'Retiro', valor: -500, saldo: 500 }
    Given path 'movimientos'
    When method get
    * def movs = karate.filter(response, x => x.numeroCuenta == datos.numeroCuenta)
    Then match movs == '#[4]'
    And match movs[*].reversaDe contains original
    Given path 'movimientos', original
    And header Idempotency-Key = java.util.UUID.randomUUID() + ''
    And request { valor: -400 }
    When method put
    Then status 409
    And match response.mensaje == 'El movimiento ya fue corregido'
    * call read('classpath:karate/eliminar-cuenta.feature') { id: '#(id)' }

  Scenario: PUT /movimientos/{id} con la misma clave repite la respuesta
    * def id = crearCuenta(cuenta)
    Given path 'movimientos'
    And header Idempotency-Key = datos.clave
    And request { numeroCuenta: '#(datos.numeroCuenta)', valor: -100 }
    When method post
    Then status 201
    * def original = response.id
    * def claveCorreccion = java.util.UUID.randomUUID() + ''
    Given path 'movimientos', original
    And header Idempotency-Key = claveCorreccion
    And request { valor: -200 }
    When method put
    Then status 200
    * def corregido = response.id
    Given path 'movimientos', original
    And header Idempotency-Key = claveCorreccion
    And request { valor: -200 }
    When method put
    Then status 200
    And match response.id == corregido
    * call read('classpath:karate/eliminar-cuenta.feature') { id: '#(id)' }

  Scenario: PUT /movimientos/{id} que deja saldo negativo responde 422
    * def id = crearCuenta(cuenta)
    Given path 'movimientos'
    And header Idempotency-Key = datos.clave
    And request { numeroCuenta: '#(datos.numeroCuenta)', valor: -100 }
    When method post
    Then status 201
    * def original = response.id
    Given path 'movimientos', original
    And header Idempotency-Key = java.util.UUID.randomUUID() + ''
    And request { valor: -5000 }
    When method put
    Then status 422
    And match response.mensaje == 'Saldo no disponible'
    * call read('classpath:karate/eliminar-cuenta.feature') { id: '#(id)' }

  Scenario: PUT /movimientos/{id} con valor 0 responde 400
    Given path 'movimientos', 1
    And header Idempotency-Key = datos.clave
    And request { valor: 0 }
    When method put
    Then status 400

  Scenario: PUT /movimientos/{id} inexistente responde 404
    Given path 'movimientos', 999999999
    And header Idempotency-Key = datos.clave
    And request { valor: -10 }
    When method put
    Then status 404
    And match response.mensaje == 'El movimiento con id 999999999 no existe'

  Scenario: PUT /movimientos/{id} sobre un reverso responde 409
    * def id = crearCuenta(cuenta)
    Given path 'movimientos'
    And header Idempotency-Key = datos.clave
    And request { numeroCuenta: '#(datos.numeroCuenta)', valor: -100 }
    When method post
    Then status 201
    * def original = response.id
    Given path 'movimientos', original
    And header Idempotency-Key = java.util.UUID.randomUUID() + ''
    And request { valor: -50 }
    When method put
    Then status 200
    Given path 'movimientos'
    When method get
    * def reversos = karate.filter(response, x => x.numeroCuenta == datos.numeroCuenta && x.reversaDe == original)
    * def reverso = reversos[0].id
    Given path 'movimientos', reverso
    And header Idempotency-Key = java.util.UUID.randomUUID() + ''
    And request { valor: -50 }
    When method put
    Then status 409
    And match response.mensaje == 'Un movimiento de reverso no se puede corregir'
    * call read('classpath:karate/eliminar-cuenta.feature') { id: '#(id)' }

  Scenario: Dos retiros sucesivos sobre el mismo saldo: solo el primero se aprueba
    * def id = crearCuenta(cuenta)
    * def primero = call read('classpath:karate/retiro.feature') { clave: '#(java.util.UUID.randomUUID() + "")', numeroCuenta: '#(datos.numeroCuenta)', valor: -700 }
    * def segundo = call read('classpath:karate/retiro.feature') { clave: '#(java.util.UUID.randomUUID() + "")', numeroCuenta: '#(datos.numeroCuenta)', valor: -700 }
    * match primero.estado == 201
    * match segundo.estado == 422
    * call read('classpath:karate/eliminar-cuenta.feature') { id: '#(id)' }
