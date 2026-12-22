@ignore
Feature: Ayuda: elimina una cuenta por id

  Scenario:
    Given url accountUrl
    And path 'cuentas', id
    When method delete
    Then status 204
