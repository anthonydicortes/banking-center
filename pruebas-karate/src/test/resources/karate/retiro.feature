@ignore
Feature: Ayuda: intenta un retiro y devuelve el estado HTTP

  Scenario:
    Given url accountUrl
    And path 'movimientos'
    And header Idempotency-Key = clave
    And request { numeroCuenta: '#(numeroCuenta)', valor: '#(valor)' }
    When method post
    * def estado = responseStatus
