CREATE DATABASE IF NOT EXISTS sweetspirits_blogs;
CREATE DATABASE IF NOT EXISTS sweetspirits_usuarios;
CREATE DATABASE IF NOT EXISTS sweetspirits_compras;
CREATE DATABASE IF NOT EXISTS sweetspirits_productos;

GRANT ALL PRIVILEGES ON sweetspirits_blogs.*     TO 'sweetspirits'@'%';
GRANT ALL PRIVILEGES ON sweetspirits_usuarios.*  TO 'sweetspirits'@'%';
GRANT ALL PRIVILEGES ON sweetspirits_compras.*   TO 'sweetspirits'@'%';
GRANT ALL PRIVILEGES ON sweetspirits_productos.* TO 'sweetspirits'@'%';
FLUSH PRIVILEGES;