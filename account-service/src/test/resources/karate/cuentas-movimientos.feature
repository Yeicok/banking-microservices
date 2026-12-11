Feature: Accounts, movements and statement report

  Background:
    * url karate.properties['baseUrl']
    * def today = karate.properties['today']

  Scenario: Spec use cases end to end
    # accounts
    Given path 'cuentas'
    And request { numeroCuenta: '478758', tipoCuenta: 'Ahorros', saldoInicial: 2000, estado: true, clienteId: 'jlema' }
    When method post
    Then status 201
    And match response.saldoDisponible == 2000

    Given path 'cuentas'
    And request { numeroCuenta: '225487', tipoCuenta: 'Corriente', saldoInicial: 100, estado: true, clienteId: 'mmontalvo' }
    When method post
    Then status 201
    And match response.saldoDisponible == 100

    Given path 'cuentas'
    And request { numeroCuenta: '495878', tipoCuenta: 'Ahorros', saldoInicial: 0, estado: true, clienteId: 'josorio' }
    When method post
    Then status 201
    And match response.saldoDisponible == 0

    Given path 'cuentas'
    And request { numeroCuenta: '496825', tipoCuenta: 'Ahorros', saldoInicial: 540, estado: true, clienteId: 'mmontalvo' }
    When method post
    Then status 201
    And match response.saldoDisponible == 540

    Given path 'cuentas'
    And request { numeroCuenta: '585545', tipoCuenta: 'Corriente', saldoInicial: 1000, estado: true, clienteId: 'jlema' }
    When method post
    Then status 201
    And match response.saldoDisponible == 1000

    # movements
    Given path 'movimientos'
    And request { numeroCuenta: '478758', valor: -575 }
    When method post
    Then status 201
    And match response.saldo == 1425
    And match response.tipoMovimiento == 'Retiro'
    * def firstMovementId = response.id

    Given path 'movimientos'
    And request { numeroCuenta: '225487', valor: 600 }
    When method post
    Then status 201
    And match response.saldo == 700
    And match response.tipoMovimiento == 'Deposito'

    Given path 'movimientos'
    And request { numeroCuenta: '495878', valor: 150 }
    When method post
    Then status 201
    And match response.saldo == 150

    Given path 'movimientos'
    And request { numeroCuenta: '496825', valor: -540 }
    When method post
    Then status 201
    And match response.saldo == 0

    # insufficient balance
    Given path 'movimientos'
    And request { numeroCuenta: '496825', valor: -1 }
    When method post
    Then status 422
    And match response.detail == 'Saldo no disponible'

    # update latest movement of 478758: balance recomputed from 2000
    Given path 'movimientos', firstMovementId
    And request { valor: -1000 }
    When method put
    Then status 200
    And match response.saldo == 1000

    Given path 'cuentas', '478758'
    When method get
    Then status 200
    And match response.saldoDisponible == 1000

    # report
    Given path 'reportes'
    And param fecha = today + ',' + today
    And param cliente = 'mmontalvo'
    When method get
    Then status 200
    And match response.movimientos == '#[2]'
    And match each response.movimientos contains { Cliente: 'Marianela Montalvo' }
