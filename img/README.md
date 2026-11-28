# Menu image storage

Uploaded menu images are written to `img/menu/` by the API container.
This directory is bind-mounted into the API container and is not baked into
the Docker image.

For Linux hosts, make sure the bind-mounted directory is writable by container
UID/GID `10001:10001`.
