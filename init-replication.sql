-- Create the replication user
CREATE USER replicator WITH REPLICATION ENCRYPTED PASSWORD 'replicator_password';

-- Allow the replicator user to connect from any host
-- (In a real production env, you would restrict this to the replica's IP/subnet)
SELECT pg_reload_conf();
