# Настройка параметров Ollama API

## Обновленные возможности

### 1. Квантование
- **Включено** (`useQuantization: true`): Быстрее, использует меньше памяти, но немного теряет в точности
- **Выключено** (`useQuantization: false`): Максимальная точность, но медленнее и требует больше ресурсов

### 2. Контекстное окно (contextWindow)
- **2048**: Для быстрых ответов и простых задач
- **4096**: Стандартное значение для большинства задач
- **8192**: Для аналитических задач с большим объемом данных
- **16384**: Для технических задач и анализа кода

### 3. Температура (temperature)
- **0.1-0.2**: Максимальная точность, аналитика, технические задачи
- **0.3-0.4**: Сбалансированные ответы
- **0.8-0.9**: Творческие задачи, генерация идей

### 4. Max Tokens (maxTokens)
- **256**: Короткие ответы
- **512-768**: Стандартные ответы
- **1024-2048**: Подробные анализи
- **1536**: Оптимально для кода

## Режимы работы

### Режимы запросов через POST /message:

1. **default**: `{"mode": "default", "message": "ваш вопрос"}`
   - Базовые настройки

2. **precise**: `{"mode": "precise", "message": "ваш вопрос"}`
   - Температура: 0.1
   - Max tokens: 1024
   - Контекст: 8192
   - Квантование: выключено

3. **creative**: `{"mode": "creative", "message": "ваш вопрос"}`
   - Температура: 0.8
   - Max tokens: 2048
   - Контекст: 4096
   - Квантование: включено

4. **code**: `{"mode": "code", "message": "ваш вопрос"}`
   - Температура: 0.2
   - Max tokens: 1536
   - Контекст: 16384
   - Квантование: выключено

5. **fast**: `{"mode": "fast", "message": "ваш вопрос"}`
   - Температура: 0.3
   - Max tokens: 256
   - Контекст: 2048
   - Квантование: включено

6. **template**: `{"mode": "template", "message": "ваш вопрос", "taskType": "analysis"}`
   - Поддерживаемые taskType: "analysis", "qa", "creative", "technical", "general"

7. **custom**: `{"mode": "custom", "message": "ваш вопрос", "temperature": 0.5, "maxTokens": 1000, "contextWindow": 4096, "useQuantization": true}`
   - Полный контроль над параметрами

## Prompt-шаблоны для разных задач

### Аналитические задачи (analysis)
```
You are an expert analyst. Follow this structure:
1. Main points summary
2. Detailed analysis
3. Key insights
4. Recommendations

Be thorough but concise.
```

### Вопросы и ответы (qa)
```
You are a precise Q&A assistant.
- Answer questions directly and accurately
- Provide evidence when possible
- Acknowledge uncertainty
- Use clear, structured format
```

### Творческие задачи (creative)
```
You are a creative assistant.
- Generate original and engaging content
- Use vivid descriptions
- Think outside the box
- Maintain coherence and flow
```

### Технические задачи (technical)
```
You are a technical expert.
- Provide accurate technical information
- Use appropriate terminology
- Include practical examples
- Suggest best practices
```

## Примеры запросов

```bash
# Точный анализ
curl -X POST http://localhost:8080/message \
  -H "Content-Type: application/json" \
  -d '{"mode": "precise", "message": "Проанализируй преимущества и недостатки микросервисной архитектуры"}'

# Творческая задача
curl -X POST http://localhost:8080/message \
  -H "Content-Type: application/json" \
  -d '{"mode": "creative", "message": "Придумай название для стартапа по доставке здоровой еды"}'

# Генерация кода
curl -X POST http://localhost:8080/message \
  -H "Content-Type: application/json" \
  -d '{"mode": "code", "message": "Напиши функцию на Python для сортировки массива методом быстрой сортировки"}'

# С шаблоном
curl -X POST http://localhost:8080/message \
  -H "Content-Type: application/json" \
  -d '{"mode": "template", "message": "Объясни принцип работы квантовых компьютеров", "taskType": "technical"}'

# Кастомные параметры
curl -X POST http://localhost:8080/message \
  -H "Content-Type: application/json" \
  -d '{"mode": "custom", "message": "Ваш вопрос", "temperature": 0.7, "maxTokens": 800, "useQuantization": false}'
```

## Рекомендации по оптимизации

### Для скорости:
- Используйте режим `fast`
- Включите квантование
- Уменьшите max_tokens и контекстное окно

### Для точности:
- Используйте режимы `precise` или `code`
- Отключите квантование
- Увеличьте контекстное окно при необходимости

### Для креативности:
- Используйте режим `creative`
- Повышенная температура (0.8-0.9)
- Больший max_tokens для развернутых ответов