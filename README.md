# minidropbox-distribuidos — Ana Nicolás y Julia Sáenz

Sistema cliente-servidor en Java para sincronizar una carpeta local de cada cliente con una carpeta central en el servidor mediante sockets TCP, concurrencia, hashes SHA-256 y persistencia en XML con DOM.

## Descripción
Permite mantener sincronizados ficheros entre varios clientes y un servidor central. El servidor acepta conexiones TCP y atiende a cada cliente en un hilo de un pool. Para evitar transferencias innecesarias, cada fichero se identifica con su hash SHA-256 y su fecha de última modificación; si existe en ambos lados con distinto contenido, gana la versión más reciente. El cliente permite ejecutar comandos por consola y también sincroniza automáticamente cada 100 segundos. Además, el servidor guarda y reutiliza su inventario en un archivo XML (`servidor_estado.xml`) mediante DOM para no recalcular hashes al arrancar si el fichero no ha cambiado.

## Estructura del proyecto
- `compartido`: clases comunes (`Protocolo`, `Transferencia`, `Escaner`, `InfoFichero`, `Hash`) para las reglas del protocolo, envío/recepción de líneas y bytes, escaneo de carpetas y cálculo de hashes.
- `servidor`: servidor concurrente (`ServidorSync`, `AtenderCliente`, `AlmacenServidor`) que gestiona las sesiones, los ficheros temporales y el índice en memoria.
- `cliente`: aplicación de consola (`ClienteSync`, `Sincronizador`, `Planificador`) para interactuar con el servidor, comparar inventarios y lanzar sincronizaciones manuales o periódicas.
- `xml`: utilidad de persistencia (`InventarioXml`) con DOM para leer y escribir el estado del inventario en XML.

## Protocolo de comunicación (TCP)
- `HELLO <usuario>` -> `OK` (o `ERROR` con motivo)
- `LIST` -> `OK` + número de ficheros + datos de cada fichero
- `PUT <nombre> <fecha>` -> `OK` + envío de tamaño y bytes del fichero -> `OK` (o `ERROR`)
- `GET <nombre>` -> `OK` + fecha + recepción de tamaño y bytes del fichero (o `ERROR`)
- `SALIR` -> cierre de conexión
