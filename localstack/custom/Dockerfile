FROM localstack/localstack:3.0

# Copy script into container with executable permissions
COPY init.sh /etc/localstack/init/ready.d/init.sh
RUN chmod +x /etc/localstack/init/ready.d/init.sh
