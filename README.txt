===============================================================================
                          README - PROYECTO BLUEMOON
===============================================================================
Nombre del Proyecto: BlueMoon
Descripcion: Aplicacion de Bienestar Digital para el seguimiento y control
del tiempo de uso de aplicaciones en dispositivos Android.
===============================================================================

-------------------------------------------------------------------------------
1. DESCRIPCION DEL PROYECTO
-------------------------------------------------------------------------------
BlueMoon permite a los usuarios monitorear el tiempo en primer plano que dedican
a distintas aplicaciones, clasificar su consumo en categorias (Redes Sociales,
Entretenimiento, Productividad y Otros), establecer limites temporales y mantener
un registro personal de notas en un diario integrado.

-------------------------------------------------------------------------------
2. PERMISOS REQUERIDOS Y CONFIGURACION DEL USUARIO
-------------------------------------------------------------------------------
Para que la aplicacion funcione correctamente, el usuario debe otorgar
permisos especificos del sistema operativo. Sin estos permisos, la app no
podra leer los datos de uso ni emitir alertas de tiempo.

2.1 Permiso de Acceso a Datos de Uso (OBLIGATORIO)
--------------------------------------------------
- Permiso Tecnico: android.permission.PACKAGE_USAGE_STATS
- Funcion: Permite a la aplicacion leer el tiempo exacto que el usuario pasa
  en cada aplicacion instalada.
- Como otorgarlo:
  Debido a que es un permiso especial de privacidad, Android no permite
  otorgarlo mediante un cuadro de dialogo directo. El usuario debe:
  1. Abrir la aplicacion BlueMoon.
  2. Si es la primera vez, la app mostrara una solicitud de redireccion.
  3. Ir a: Ajustes del dispositivo -> Seguridad / Privacidad -> Acceso a datos de uso.
  4. Buscar "BlueMoon" en la lista de aplicaciones.
  5. Activar el conmutador para "Permitir el acceso a datos de uso".

2.2 Permiso de Notificaciones (RECOMENDADO EN ANDROID 13 O SUPERIOR)
--------------------------------------------------------------------
- Permiso Tecnico: android.permission.POST_NOTIFICATIONS
- Funcion: Permite a la aplicacion enviar alertas cuando el usuario este por
  alcanzar o haya superado su limite de tiempo configurado.
- Como otorgarlo:
  Al iniciar la app en Android 13 (API 33) o superior, aparecera una ventana
  emergente pidiendo confirmacion. Debe seleccionarse la opcion "Permitir".

2.3 Permiso de Servicios en Primer Plano / Ejecucion en Segundo Plano
---------------------------------------------------------------------
- Permiso Tecnico: android.permission.FOREGROUND_SERVICE
- Funcion: Mantiene el servicio de monitoreo en segundo plano para registrar
  las aplicaciones abiertas de forma continua.
- Como otorgarlo:
  Se otorga automaticamente al instalar la aplicacion desde Android Manifest,
  pero el usuario debe asegurarse de no restringir el uso de bateria en segundo
  plano para BlueMoon desde los Ajustes de Bateria del dispositivo.

-------------------------------------------------------------------------------
3. INSTRUCCIONES DE INSTALACION Y EJECUCION
-------------------------------------------------------------------------------
 Descargar el archivo APK desde la carpeta proporcionada
Asegurarse de tener los permisos para instalar apps de fuentes no oficiales 
Instalar la aplicaci¨®n y aceptar los permisos 


-------------------------------------------------------------------------------


===============================================================================
                         BlueMoon - Bienestar Digital
===============================================================================
