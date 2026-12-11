Feature: Customer management API

  Background:
    * url karate.properties['baseUrl']
    * def customer =
      """
      {
        "nombre": "Jose Lema", "genero": "MASCULINO", "edad": 35,
        "identificacion": "1001001001", "direccion": "Otavalo sn y principal",
        "telefono": "098254785", "clienteId": "jlema", "contrasena": "1234", "estado": true
      }
      """

  Scenario: Customer lifecycle
    # create
    Given path 'clientes'
    And request customer
    When method post
    Then status 201
    And match response.contrasena == '#notpresent'
    And match response.estado == true
    * def id = response.id

    # duplicate clienteId
    Given path 'clientes'
    And request customer
    When method post
    Then status 409

    # patch estado only
    Given path 'clientes', id
    And request { estado: false }
    When method patch
    Then status 200
    And match response.estado == false
    And match response.direccion == 'Otavalo sn y principal'

    # full update
    Given path 'clientes', id
    And request { nombre: 'Jose Lema', genero: 'MASCULINO', edad: 35, direccion: 'Amazonas y NNUU', telefono: '098254785', contrasena: '1234', estado: true }
    When method put
    Then status 200
    And match response.direccion == 'Amazonas y NNUU'

    # delete then 404
    Given path 'clientes', id
    When method delete
    Then status 204

    Given path 'clientes', id
    When method get
    Then status 404
