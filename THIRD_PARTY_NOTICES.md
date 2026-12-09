# Third-party notices

## Libraries bundled in the mod JAR

The MIT license text below applies to each of these components.

| Component | Version | Upstream copyright |
| --- | --- | --- |
| [Player Animator (`player-animation-lib-fabric`)](https://github.com/KosmX/minecraftPlayerAnimator/blob/1.20/LICENSE) | `1.0.2-rc1+1.20` | Copyright (c) 2022 KosmX |
| [Pehkui](https://github.com/Virtuoel/Pehkui/blob/3.7.8/LICENSE) | `3.7.8+1.14.4-1.20.1` | Copyright (c) 2019 - 2023 Virtuoel |
| [KanosConfig](https://github.com/Virtuoel/KanosConfig), nested inside Pehkui | `0.4.1` | Copyright (c) 2021 - 2023 Virtuoel |

Player Animator's bundled JAR omits its license file. The upstream copyright and full MIT terms are reproduced here for redistribution. Pehkui and KanosConfig also carry their licenses in their own JARs.

```text
MIT License

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
```

## External runtime dependencies

- [Fabric Loader](https://github.com/FabricMC/fabric-loader/blob/0.20.1/LICENSE) `0.20.1`, FabricMC contributors, Apache-2.0.
- [Fabric API](https://github.com/FabricMC/fabric/blob/1.20.1/LICENSE) `0.92.12+1.20.1`, FabricMC contributors, Apache-2.0.

## Build tooling and mappings

- **Gradle Wrapper 8.10.2.** Copyright 2015 the original author or authors. The repository includes the wrapper scripts and JAR under the [Apache License, Version 2.0](https://www.apache.org/licenses/LICENSE-2.0). The wrapper JAR contains a copy at `META-INF/LICENSE`.
- **Official Mojang Mappings for Minecraft 1.20.1.** Copyright (c) 2020 Microsoft Corporation, as stated in the mapping files. The mappings are provided as-is under their own terms, which permit copying and use for development and prohibit redistribution of the complete, unmodified mappings. Loom obtains them and the Minecraft game JARs during the build. The source repository and mod release JAR exclude the raw mapping files and Minecraft game JARs. Use and modification of the mappings and Minecraft code are subject to the [Minecraft EULA](https://www.minecraft.net/en-us/eula).
