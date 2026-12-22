function fn() {
  return {
    customerUrl: karate.properties['customer.url'] || 'http://localhost:8081',
    accountUrl: karate.properties['account.url'] || 'http://localhost:8082'
  };
}
