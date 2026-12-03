# Ok2Curl [![CI](https://github.com/mrmike/Ok2Curl/actions/workflows/push.yml/badge.svg)](https://github.com/mrmike/Ok2Curl/actions/workflows/push.yml) [![Release](https://jitpack.io/v/mrmike/Ok2Curl.svg)](https://jitpack.io/#mrmike/Ok2Curl)

Simple way to transform OkHttp requests into curl logs.

## Supported OkHttp versions
- **Ok2Curl `0.9.0+`** requires **OkHttp 5.x** (JVM 8+ / Android API 21+).
- **Ok2Curl `0.8.0`** supports **OkHttp 4.x**.

## Usage
Add the library to your project dependencies. The library is hosted on Maven Central.

Kotlin DSL (`build.gradle.kts`):
```kotlin
repositories {
    mavenCentral()
}

dependencies {
    implementation("com.github.mrmike:ok2curl:0.9.0")
}
```

Groovy (`build.gradle`):
```groovy
repositories {
    mavenCentral()
}

dependencies {
    implementation 'com.github.mrmike:ok2curl:0.9.0'
}
```

To start logging requests with Ok2Curl, add `CurlInterceptor` to your `OkHttpClient`. `Logger` is a Kotlin SAM (`fun interface`), so you can pass a lambda directly:

```kotlin
val client = OkHttpClient.Builder()
    .addInterceptor(CurlInterceptor { message ->
        Log.v("Ok2Curl", message)
    })
    .build()
```

## Result
With Ok2Curl set up correctly every executed request will be transformed into a curl log, e.g.:
```shell
adb logcat -s "Ok2Curl"
curl -X GET -H "Cache-Control:max-stale=2147483647, only-if-cached" "https://api.github.com/repos/vmg/redcarpet/issues?state=closed"
```

## Network interceptors
By default Ok2Curl uses application interceptors from OkHttp which is adequate for most cases. Sometimes you may want to use a network interceptor, e.g. to log cookies set via [CookieHandler](https://docs.oracle.com/javase/8/docs/api/java/net/CookieHandler.html). In such a case add the interceptor as below:

```kotlin
val client = OkHttpClient.Builder()
    .addNetworkInterceptor(CurlInterceptor { message ->
        Log.v("Ok2Curl", message)
    })
    .build()
```

To learn more about Interceptors in OkHttp take a look here: https://square.github.io/okhttp/features/interceptors/

## Configuration

`CurlInterceptor` accepts an optional `Configuration` object. With `Configuration` you can specify:
* `headerModifiers` - custom logic for modifying header values
* `components` - list of required command components
* `flags` - optional curl flags
* `limit` - bytes limit for body
* `delimiter` - delimiter for command components

```kotlin
class Configuration @JvmOverloads constructor(
    val headerModifiers: List<HeaderModifier> = emptyList(),
    val components: List<CommandComponent> = CommandComponent.DEFAULT,
    val flags: Flags = Flags.EMPTY,
    val limit: Long = 1024L * 1024L,
    val delimiter: String = " "
)
```

## Header modifiers
Ok2Curl allows you to modify any header before creating a curl command. Implement [HeaderModifier](https://github.com/mrmike/Ok2Curl/blob/main/ok2curl/src/main/java/com/moczul/ok2curl/modifier/HeaderModifier.kt) and pass it in `Configuration`. See [MainActivity.kt](https://github.com/mrmike/Ok2Curl/blob/main/sample/src/main/java/com/moczul/sample/MainActivity.kt) for reference.

```kotlin
val modifier = BasicAuthorizationHeaderModifier(AndroidBase64Decoder())
val configuration = Configuration(headerModifiers = listOf(modifier))
val curlInterceptor = CurlInterceptor(configuration) { message ->
    Log.v("Ok2Curl", message)
}
```

## Command Components
With Ok2Curl configuration you can specify a list of components for the curl command. For instance, you can skip header, body, and flag components:

```kotlin
val components = listOf(CommandComponent.Curl, CommandComponent.Method, CommandComponent.Url)
val configuration = Configuration(components = components)
val curlInterceptor = CurlInterceptor(configuration) { message ->
    Log.v("Ok2Curl", message)
}
```

As a result, `CurlInterceptor` will log the simplified command:
```shell
# Headers, body and flags are skipped
curl -X GET "https://api.github.com/repos/vmg/redcarpet/issues?state=closed"
```

## Flags
Ok2Curl supports basic curl options:

```kotlin
val flags = Flags.builder()
    .insecure()
    .connectTimeout(seconds = 120)
    .retry(5)
    .build()
val configuration = Configuration(flags = flags)
val curlInterceptor = CurlInterceptor(configuration) { message ->
    Log.v("Ok2Curl", message)
}
```

Every curl command will start with `curl --insecure --connect-timeout 120 --retry 5 ...`.

### Supported options
* `--insecure`
* `--max-time seconds`
* `--connect-timeout seconds`
* `--retry num`
* `--compressed`
* `--location`

If you would like to support any new options, please feel free to open a PR. A full list of curl options is available [here](https://curl.se/docs/manpage.html).

## License

    Copyright 2018 Michał Moczulski

    Licensed under the Apache License, Version 2.0 (the "License");
    you may not use this file except in compliance with the License.
    You may obtain a copy of the License at

       http://www.apache.org/licenses/LICENSE-2.0

    Unless required by applicable law or agreed to in writing, software
    distributed under the License is distributed on an "AS IS" BASIS,
    WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
    See the License for the specific language governing permissions and
    limitations under the License.
