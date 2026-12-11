CREATE DATABASE IF NOT EXISTS donaciones_db;
CREATE DATABASE IF NOT EXISTS incentivos_db;
CREATE DATABASE IF NOT EXISTS notificaciones_db;

GRANT ALL PRIVILEGES ON donaciones_db.* TO 'donatrack'@'%';
GRANT ALL PRIVILEGES ON incentivos_db.* TO 'donatrack'@'%';
GRANT ALL PRIVILEGES ON notificaciones_db.* TO 'donatrack'@'%';
FLUSH PRIVILEGES;