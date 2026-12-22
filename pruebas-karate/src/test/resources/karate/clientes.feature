Feature: API de clientes (customer-service)

  Background:
    * url customerUrl
    * def datos = call read('classpath:karate/datos.js')
    * def cliente =
      """
      { nombre: 'Cliente Karate', genero: 'Femenino', fechaNacimiento: '1990-01-31',
        identificacion: '#(datos.identificacion)', direccion: 'Calle 1', telefono: '3001234567',
        contrasena: 'secreta', estado: true }
      """

  Scenario: GET /clientes lista los clientes de la semilla
    Given path 'clientes'
    When method get
    Then status 200
    And match response == '#[_ > 2]'
    And match response[*].nombre contains 'Jose Lema'
    And match each response contains { clienteId: '#number', nombre: '#string', estado: '#boolean' }
    And match each response !contains { contrasena: '#notnull' }

  Scenario: POST /clientes crea el cliente, devuelve Location y no expone la contraseña
    Given path 'clientes'
    And request cliente
    When method post
    Then status 201
    And match response.nombre == 'Cliente Karate'
    And match response.edad == '#number'
    And match response.identificacion == datos.identificacion
    And match karate.keysOf(response) !contains 'contrasena'
    And match responseHeaders['Location'][0] contains '/clientes/' + response.clienteId
    * def id = response.clienteId
    Given path 'clientes', id
    When method delete
    Then status 204

  Scenario: POST /clientes repetido con la misma identificación no crea otro (200)
    Given path 'clientes'
    And request cliente
    When method post
    Then status 201
    * def id = response.clienteId
    Given path 'clientes'
    And request cliente
    When method post
    Then status 200
    And match response.clienteId == id
    Given path 'clientes', id
    When method delete
    Then status 204

  Scenario: POST /clientes con datos inválidos responde 400
    Given path 'clientes'
    And request ({ nombre: '' })
    When method post
    Then status 400
    And match response.error == 'Solicitud inválida'
    And match response.estado == 400
    And match response.mensaje contains 'nombre: es obligatorio'

  Scenario: POST /clientes con cuerpo ilegible responde 400
    Given path 'clientes'
    And header Content-Type = 'application/json'
    And request '{no es json'
    When method post
    Then status 400
    And match response.mensaje == 'El cuerpo de la solicitud es inválido'

  Scenario: GET /clientes/{id} consulta un cliente
    Given path 'clientes'
    And request cliente
    When method post
    Then status 201
    * def id = response.clienteId
    Given path 'clientes', id
    When method get
    Then status 200
    And match response.clienteId == id
    And match response.nombre == 'Cliente Karate'
    Given path 'clientes', id
    When method delete
    Then status 204

  Scenario: GET /clientes/{id} inexistente responde 404 con mensaje
    Given path 'clientes', 999999999
    When method get
    Then status 404
    And match response.error == 'No encontrado'
    And match response.mensaje == 'El cliente con id 999999999 no existe'
    And match response.ruta == '/clientes/999999999'

  Scenario: GET /clientes/{id} con id no numérico responde 400
    Given path 'clientes', 'abc'
    When method get
    Then status 400
    And match response.error == 'Solicitud inválida'
    And match response.mensaje == "El parámetro 'id' tiene un valor inválido"

  Scenario: PUT /clientes/{id} actualiza el cliente
    Given path 'clientes'
    And request cliente
    When method post
    Then status 201
    * def id = response.clienteId
    * set cliente.nombre = 'Cliente Karate Editado'
    * set cliente.estado = false
    Given path 'clientes', id
    And request cliente
    When method put
    Then status 200
    And match response.nombre == 'Cliente Karate Editado'
    And match response.estado == false
    Given path 'clientes', id
    When method delete
    Then status 204

  Scenario: PUT /clientes/{id} con identificación de otro cliente responde 409
    Given path 'clientes'
    And request cliente
    When method post
    Then status 201
    * def id = response.clienteId
    * def otro = karate.merge(cliente, { identificacion: '1700000001' })
    Given path 'clientes', id
    And request otro
    When method put
    Then status 409
    And match response.error == 'Conflicto'
    And match response.mensaje == 'Ya existe un cliente con la misma identificación'
    Given path 'clientes', id
    When method delete
    Then status 204

  Scenario: PUT /clientes/{id} inexistente responde 404
    Given path 'clientes', 999999999
    And request cliente
    When method put
    Then status 404
    And match response.mensaje == 'El cliente con id 999999999 no existe'

  Scenario: DELETE /clientes/{id} elimina y luego el cliente no existe
    Given path 'clientes'
    And request cliente
    When method post
    Then status 201
    * def id = response.clienteId
    Given path 'clientes', id
    When method delete
    Then status 204
    Given path 'clientes', id
    When method get
    Then status 404

  Scenario: DELETE /clientes/{id} inexistente responde 404
    Given path 'clientes', 999999999
    When method delete
    Then status 404
    And match response.error == 'No encontrado'
