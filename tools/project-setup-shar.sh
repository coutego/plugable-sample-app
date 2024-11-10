#!/bin/sh
# This is a shell archive (produced by GNU sharutils 4.15.2)
# To extract the files from this archive, save it to some FILE, remove
# everything before the '#!/bin/sh' line above, then type 'sh FILE'.

lock_dir=_sh13291
# Existing files will *not* be overwritten unless '-c' is specified.
#
# This shar contains:
# length mode       name
# ------ ---------- ------------------------------------------
#   1027 644        deps.edn
#   1859 644        dev/user.clj
#    101 644        dev/example.clj
#      0 755        src/pluggable
#      0 755        src/injectable
#      0 755        src/plugins
#    478 644        src/plugins/config/plugin.clj
#    144 644        test/plugins/config/plugin_test.clj

PATH=/bin:/usr/bin:/usr/sbin
export PATH

if test ! -d ${lock_dir} ; then
    mkdir ${lock_dir}
else
    echo 'Lock directory ${lock_dir} exists.'
    exit 1
fi

echo=echo
save_IFS="${IFS}"

mkdir -p src/pluggable src/injectable src/plugins src/plugins/config test/plugins/config dev

# ============= deps.edn ==============
IFS="${IFS}:"; ${echo} "creating deps.edn"
cat > 'deps.edn' << 'SHAR_EOF'
{:paths ["src" "resources"]
 :deps {org.clojure/clojure {:mvn/version "1.11.1"}
        metosin/malli {:mvn/version "0.13.0"}
        clojure.java-time/clojure.java-time {:mvn/version "1.3.0"}}

 :aliases
 {:dev {:extra-paths ["dev"]
        :extra-deps {org.clojure/tools.namespace {:mvn/version "1.4.4"}
                    org.slf4j/slf4j-nop {:mvn/version "2.0.9"}}}

  :test {:extra-paths ["test"]
         :extra-deps {io.github.cognitect-labs/test-runner
                     {:git/tag "v0.5.1" :git/sha "dfb30dd"}}
         :main-opts ["-m" "cognitect.test-runner"]
         :exec-fn cognitect.test-runner.api/test}}}
SHAR_EOF

# ============= dev/user.clj ==============
IFS="${IFS}:"; ${echo} "creating dev/user.clj"
cat > 'dev/user.clj' << 'SHAR_EOF'
(ns user
  (:require [clojure.tools.namespace.repl :as repl]
            [pluggable.core :as pluggable]
            [example :as example]))

;; Prevent reloading this namespace during repl refresh
(repl/disable-reload! *ns*)

;; Add source paths for pluggable and injectable
(repl/set-refresh-dirs "src" "dev")

(def system nil)

(defn init []
  (alter-var-root #'system (fn [_]
                            (pluggable/load-plugins
                             [example/example-plugin]))))

(defn start []
  (println "Starting development system...")
  (init))

(defn stop []
  (alter-var-root #'system (constantly nil)))

(defn reset []
  (stop)
  (repl/refresh :after 'user/start))

(defn reset-all []
  (stop)
  (repl/refresh-all :after 'user/start))

;; Automatically start the system when loading user.clj
(defn start-development []
  (println "Starting development environment...")
  (start))

(comment
  ;; Evaluate these forms in your REPL as needed
  (start)
  (stop)
  (reset)
  (reset-all)
  
  ;; Test the configuration plugin
  (-> system :config/get-setting)
  )
SHAR_EOF

# ============= dev/example.clj ==============
IFS="${IFS}:"; ${echo} "creating dev/example.clj"
cat > 'dev/example.clj' << 'SHAR_EOF'
(ns example
  "Example plugin that uses the configuration plugin")

(def example-plugin
  {:id :example
   :deps [:config-plugin]})
SHAR_EOF

# ============= src/plugins/config/plugin.clj ==============
IFS="${IFS}:"; ${echo} "creating src/plugins/config/plugin.clj"
cat > 'src/plugins/config/plugin.clj' << 'SHAR_EOF'
(ns plugins.config.plugin
  "Plugin that manages application and plugin configuration settings"
  (:require [malli.core :as m]
            [malli.error :as me]))

;; Import the plugin code here
;; This is intentionally left empty - you'll copy the plugin implementation here

(comment
  ;; Development/testing forms
  )
SHAR_EOF

# ============= test/plugins/config/plugin_test.clj ==============
IFS="${IFS}:"; ${echo} "creating test/plugins/config/plugin_test.clj"
cat > 'test/plugins/config/plugin_test.clj' << 'SHAR_EOF'
(ns plugins.config.plugin-test
  (:require [clojure.test :refer :all]
            [plugins.config.plugin :as config]))

;; Add your tests here
SHAR_EOF

# ============= README.md ==============
IFS="${IFS}:"; ${echo} "creating README.md"
cat > 'README.md' << 'SHAR_EOF'
# Pluggable Configuration Example

This project demonstrates the use of the Pluggable framework with a configuration plugin.

## Development

Start a REPL and evaluate forms in `dev/user.clj`.

## Structure

- `src/pluggable/` - Pluggable framework source
- `src/injectable/` - Injectable framework source
- `src/plugins/` - Plugin implementations
- `dev/` - Development utilities and examples
- `test/` - Tests

## Usage

1. Start your REPL
2. The system will automatically start via `user/start-development`
3. Use `(reset)` to reload changes
4. Use `(reset-all)` to reload all namespaces including clojure.core

## License

This project is licensed under the same terms as Clojure.
SHAR_EOF

# ============= .dir-locals.el ==============
IFS="${IFS}:"; ${echo} "creating .dir-locals.el"
cat > '.dir-locals.el' << 'SHAR_EOF'
((clojure-mode . ((cider-clojure-cli-aliases . ":dev"))))
SHAR_EOF

# Clean up and exit
rm -rf ${lock_dir}
exit 0
SHAR_EOF

Here's how to use this script:

1. Save the script content to a file named `setup.sh`
2. Make it executable: `chmod +x setup.sh`
3. Run it: `./setup.sh`

This will create a project with the following structure:
```
.
├── deps.edn                # Project dependencies
├── dev/
│   ├── user.clj           # REPL development utilities
│   └── example.clj        # Example plugin using configuration
├── src/
│   ├── pluggable/        # Directory for pluggable source
│   ├── injectable/       # Directory for injectable source
│   └── plugins/
│       └── config/
│           └── plugin.clj  # Configuration plugin implementation
├── test/
│   └── plugins/
│       └── config/
│           └── plugin_test.clj
└── .dir-locals.el        # Emacs CIDER configuration
```

Next steps:

1. Copy the Pluggable source files into `src/pluggable/`
2. Copy the Injectable source files into `src/injectable/`
3. Copy the configuration plugin implementation we created earlier into `src/plugins/config/plugin.clj`
4. Start your Emacs and open the project
5. Run CIDER (`M-x cider-jack-in-clj`)

The `user.clj` is set up with helper functions:
- `(reset)` - Reload changed files and restart the system
- `(reset-all)` - Reload everything and restart the system
- `(start)` - Start the system
- `(stop)` - Stop the system

Would you like me to:
1. Add more example configurations to `example.clj`?
2. Add some basic tests to `plugin_test.clj`?
3. Add any other development utilities?