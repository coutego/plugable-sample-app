# TUI File Explorer Plugin System

## Core Infrastructure Plugins

### Configuration Plugin
Manages application and plugin configuration.

Extension Points:
- `:config/settings` - List of configuration settings, each with name, type, validator, and other metadata

### Persistence Plugin
Provides key-value storage capabilities. Each plugin's data is automatically stored under its plugin name.

Extension Points:
- `:persistence/queries` - List of custom query definitions

### Help Plugin
Manages application help system.

Extension Points:
- `:help/topics` - List of help topics with content and metadata
- `:help/categories` - List of help category definitions

## File System Plugins

### File Navigator Plugin
Core file system navigation and management.

Extension Points:
- `:navigator/handlers` - List of filesystem handlers (local, network, virtual)
- `:navigator/actions` - List of file/directory actions
- `:navigator/filters` - List of file filtering rules
- `:navigator/sorters` - List of custom sorting definitions

### File Navigator UI Plugin
UI implementation for file navigation.

Extension Points:
- `:navigator-ui/renderers` - List of custom UI renderer definitions
- `:navigator-ui/event-handlers` - List of UI event handler definitions
- `:navigator-ui/context-menu-items` - List of context menu items
- `:navigator-ui/toolbar-items` - List of toolbar items

### Search Plugin
File search functionality.

Extension Points:
- `:search/providers` - List of search provider definitions
- `:search/indexers` - List of content indexing definitions
- `:search/result-handlers` - List of search result handler definitions
- `:search/filters` - List of search result filter definitions

### File Type Detection Plugin
File type detection and management.

Extension Points:
- `:file-type/detectors` - List of file type detection rules
- `:file-type/metadata` - List of file type metadata definitions
- `:file-type/icons` - List of file type icon definitions

## File Visualization Plugins

### File Visualizer Plugin
Base file content visualization.

Extension Points:
- `:visualizer/renderers` - List of content renderer definitions
- `:visualizer/actions` - List of visualization action definitions
- `:visualizer/formatters` - List of content formatter definitions

### Text File Renderer
Text file visualization implementation.

Extension Points:
- `:text-renderer/highlighters` - List of syntax highlighter definitions
- `:text-renderer/formatters` - List of text formatting definitions
- `:text-renderer/analyzers` - List of text analysis tool definitions

### Markdown File Renderer
Markdown-specific visualization.

Extension Points:
- `:markdown/extensions` - List of Markdown extension definitions
- `:markdown/styles` - List of custom style definitions
- `:markdown/previews` - List of preview handler definitions

### Java File Renderer
Java source code visualization.

Extension Points:
- `:java-renderer/analyzers` - List of code analysis definitions
- `:java-renderer/formatters` - List of code formatting definitions
- `:java-renderer/navigators` - List of code navigation definitions

### Text Translator Plugin
File content translation capabilities.

Extension Points:
- `:translator/providers` - List of translation provider definitions
- `:translator/languages` - List of supported language definitions
- `:translator/formatters` - List of output formatter definitions

## Utility Plugins

### Clipboard Plugin
Clipboard operation management.

Extension Points:
- `:clipboard/handlers` - List of copy/paste handler definitions
- `:clipboard/formatters` - List of content formatter definitions
- `:clipboard/transformers` - List of content transformation definitions

### Bookmark Plugin
Location bookmarking functionality.

Extension Points:
- `:bookmark/types` - List of bookmark type definitions
- `:bookmark/handlers` - List of bookmark handler definitions
- `:bookmark/organizers` - List of bookmark organization definitions

### File Stats Plugin
File statistics functionality.

Extension Points:
- `:stats/calculators` - List of statistics calculator definitions
- `:stats/visualizers` - List of statistics visualization definitions
- `:stats/aggregators` - List of data aggregation definitions

### Filter Plugin
File filtering system.

Extension Points:
- `:filter/criteria` - List of filtering criteria definitions
- `:filter/presets` - List of filter preset definitions
- `:filter/combinators` - List of filter combination definitions

### Preview Plugin
Quick file preview functionality.

Extension Points:
- `:preview/handlers` - List of preview handler definitions
- `:preview/formatters` - List of preview formatter definitions
- `:preview/cache-strategies` - List of preview caching strategy definitions

### Background Tasks Plugin
Long-running task management.

Extension Points:
- `:background/tasks` - List of background task definitions
- `:background/progress-indicators` - List of progress indicator definitions
- `:background/completion-handlers` - List of task completion handler definitions

### History Plugin
Navigation history management.

Extension Points:
- `:history/trackers` - List of history tracking definitions
- `:history/filters` - List of history filter definitions
- `:history/presenters` - List of history visualization definitions

### Syntax Highlighting Plugin
Code syntax highlighting.

Extension Points:
- `:syntax/languages` - List of language definitions
- `:syntax/themes` - List of color theme definitions
- `:syntax/formatters` - List of code formatting definitions
