@ignore
Feature: Ayuda: crea una cuenta y devuelve su id

  Scenario:
    Given url accountUrl
    And path 'cuentas'
    And request cuenta
    When method post
    Then status 201
    * def id = response.id
