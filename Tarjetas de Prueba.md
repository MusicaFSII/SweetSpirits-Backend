# Tarjetas de prueba -- Webpay

Esta documentación contiene las tarjetas de prueba que se deben utilizar
para realizar transacciones en el **ambiente de integración de Webpay**.

> **Importante:** Estos datos son exclusivamente para pruebas en el
> ambiente de integración. No deben utilizarse como tarjetas reales ni
> en el ambiente de producción.

## Tarjetas de crédito

  -----------------------------------------------------------------------------------
  Tipo de       Número de tarjeta                     CVV Fecha de      Resultado
  tarjeta                                                 expiración    esperado
  ------------- ----------------------- ----------------- ------------- -------------
  VISA          `4051 8856 0044 6623`               `123` Cualquier     Transacción
                                                          fecha válida  aprobada

  AMEX          `3700 0000 0002 032`               `1234` Cualquier     Transacción
                                                          fecha válida  aprobada

  MASTERCARD    `5186 0595 5959 0568`               `123` Cualquier     Transacción
                                                          fecha válida  rechazada

  Prepago VISA  `4051 8860 0005 6590`               `123` Cualquier     Transacción
                                                          fecha válida  aprobada

  Prepago       `5186 1741 1062 9480`               `123` Cualquier     Transacción
  MASTERCARD                                              fecha válida  rechazada
  -----------------------------------------------------------------------------------

## Tarjetas de débito Redcompra

Las siguientes tarjetas permiten probar operaciones que admiten débito
Redcompra.

  Tipo de tarjeta   Número de tarjeta       Resultado esperado
  ----------------- ----------------------- -----------------------
  Redcompra         `4051 8842 3993 7763`   Transacción aprobada
  Redcompra         `4511 3466 6003 7060`   Transacción aprobada
  Redcompra         `5186 0085 4123 3829`   Transacción rechazada

## Autenticación con RUT y clave

Si durante el flujo de pago aparece un formulario de autenticación que
solicita RUT y clave, utilizar los siguientes datos de prueba:

  Campo   Dato
  ------- ----------------
  RUT     `11.111.111-1`
  Clave   `123`

## Consideraciones

-   Utilizar estas tarjetas únicamente en el ambiente de integración de
    Webpay.
-   Para las tarjetas que solicitan CVV y fecha de expiración, ingresar
    el código indicado y cualquier fecha de expiración válida.
-   Las tarjetas Redcompra se utilizan solo en operaciones que admiten
    este medio de pago.
-   El resultado esperado (aprobado o rechazado) depende de la tarjeta
    de prueba seleccionada.
