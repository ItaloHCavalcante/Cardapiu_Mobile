import 'dart:convert';
import 'package:http/http.dart' as http;

class ApiClientException implements Exception {
  ApiClientException(this.message, {this.statusCode});
  final String message;
  final int? statusCode;

  @override
  String toString() => message;
}

class ApiClient {
  ApiClient(this.baseUrl);

  final String baseUrl;
  final http.Client _httpClient = http.Client();
  String? _token;

  void setToken(String? token) {
    _token = token;
  }

  Map<String, String> get _headers {
    final headers = <String, String>{
      'Content-Type': 'application/json',
    };
    if (_token != null && _token!.isNotEmpty) {
      headers['Authorization'] = 'Bearer $_token';
    }
    return headers;
  }

  Future<dynamic> getJson(String endpoint) async {
    final url = Uri.parse('$baseUrl$endpoint');
    try {
      final response = await _httpClient.get(url, headers: _headers);
      return _processResponse(response);
    } catch (e) {
      if (e is ApiClientException) rethrow;
      throw ApiClientException('Falha de conexão com o servidor.');
    }
  }

  Future<dynamic> postJson(String endpoint, Map<String, dynamic> body) async {
    final url = Uri.parse('$baseUrl$endpoint');
    try {
      final response = await _httpClient.post(
        url,
        headers: _headers,
        body: jsonEncode(body),
      );
      return _processResponse(response);
    } catch (e) {
      if (e is ApiClientException) rethrow;
      throw ApiClientException('Falha de conexão com o servidor.');
    }
  }

  Future<dynamic> patchJson(String endpoint, Map<String, dynamic> body) async {
    final url = Uri.parse('$baseUrl$endpoint');
    try {
      final response = await _httpClient.patch(
        url,
        headers: _headers,
        body: jsonEncode(body),
      );
      return _processResponse(response);
    } catch (e) {
      if (e is ApiClientException) rethrow;
      throw ApiClientException('Falha de conexão com o servidor.');
    }
  }

  dynamic _processResponse(http.Response response) {
    final responseData =
    response.body.isNotEmpty ? jsonDecode(response.body) : null;

    if (response.statusCode >= 200 && response.statusCode < 300) {
      return responseData;
    }

    if (responseData is Map && responseData.containsKey('mensagem')) {
      throw ApiClientException(
        responseData['mensagem'].toString(),
        statusCode: response.statusCode,
      );
    }

    throw ApiClientException(
      'Erro na requisição (${response.statusCode})',
      statusCode: response.statusCode,
    );
  }

  void close() {
    _httpClient.close();
  }
}