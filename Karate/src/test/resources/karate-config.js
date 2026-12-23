function fn() {
  // Maven/JUnit inyecta el puerto aleatorio. El CLI puede usar una instancia local en 8080.
  var props = karate.properties;
  karate.configure('connectTimeout', 3000);
  karate.configure('readTimeout', 5000);
  return {
    baseUrl: props['lab.baseUrl'] || 'http://127.0.0.1:8080',
    clienteLab: props['lab.cliente'] || 'cli',
    entornoLab: karate.env || 'local',
    rutaMascotas: 'api/mascotas'
  };
}
